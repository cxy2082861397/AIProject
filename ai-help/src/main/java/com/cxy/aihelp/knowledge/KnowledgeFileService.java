package com.cxy.aihelp.knowledge;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentByCharacterSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class KnowledgeFileService {
    private static final Logger log = LoggerFactory.getLogger(KnowledgeFileService.class);
    private static final Set<String> EXTENSIONS = Set.of("txt", "md", "pdf", "docx");
    private final JdbcTemplate jdbc;
    private final EmbeddingStore<TextSegment> store;
    private final EmbeddingModel model;
    private final Path directory;

    public KnowledgeFileService(JdbcTemplate jdbc, EmbeddingStore<TextSegment> store,
                                EmbeddingModel model, @Value("${knowledge.directory}") String directory) {
        this.jdbc = jdbc;
        this.store = store;
        this.model = model;
        this.directory = Path.of(directory).toAbsolutePath().normalize();
    }

    public record FileInfo(String id, String fileName, LocalDateTime uploadedAt, String extension) {}
    public record Page(List<FileInfo> items, long total, int page, int pageSize) {}
    private record StoredFile(FileInfo info, String storedName) {}

    public Page list(String name, int page) {
        int current = Math.max(1, page);
        String pattern = "%" + (name == null ? "" : name.trim())
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM knowledge_file WHERE file_name LIKE ? ESCAPE '!'",
                Long.class, pattern);
        List<FileInfo> items = jdbc.query(
                "SELECT id, file_name, uploaded_at, extension FROM knowledge_file " +
                "WHERE file_name LIKE ? ESCAPE '!' ORDER BY uploaded_at DESC, id DESC LIMIT 20 OFFSET ?",
                (rs, n) -> new FileInfo(rs.getString("id"), rs.getString("file_name"),
                        rs.getTimestamp("uploaded_at").toLocalDateTime(), rs.getString("extension")),
                pattern, (long) (current - 1) * 20);
        return new Page(items, total == null ? 0 : total, current, 20);
    }

    public synchronized FileInfo upload(MultipartFile file) {
        String supplied = file.getOriginalFilename();
        if (file.isEmpty() || supplied == null) throw bad("请选择非空文件");
        String name = supplied.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).trim();
        int dot = name.lastIndexOf('.');
        if (name.length() > 255 || dot < 1 || name.chars().anyMatch(Character::isISOControl))
            throw bad("文件名称无效");
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!EXTENSIONS.contains(extension)) throw bad("仅支持 txt、md、pdf、docx 文件");
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM knowledge_file WHERE file_name = ?", Integer.class, name);
        if (count != null && count > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "文件名称已存在");

        String id = UUID.randomUUID().toString();
        String storedName = id + "." + extension;
        Path target = directory.resolve(storedName);
        boolean indexingStarted = false;
        try {
            Files.createDirectories(directory);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target);
            }
            String text = extract(target, extension).trim();
            if (text.isEmpty()) throw bad("文件中没有可提取的文本");
            Metadata metadata = Metadata.from("file_id", id).put("file_name", name);
            Document document = Document.from(text, metadata);
            EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                    .documentSplitter(new DocumentByCharacterSplitter(1000, 200))
                    .embeddingModel(model).embeddingStore(store).build();
            indexingStarted = true;
            ingestor.ingest(document);
            LocalDateTime now = LocalDateTime.now();
            jdbc.update("INSERT INTO knowledge_file (id, file_name, stored_name, extension, uploaded_at) VALUES (?, ?, ?, ?, ?)",
                    id, name, storedName, extension, Timestamp.valueOf(now));
            return new FileInfo(id, name, now, extension);
        } catch (Exception e) {
            if (indexingStarted) {
                try { removeVectors(id); } catch (Exception cleanup) { log.warn("Vector cleanup failed for {}", id, cleanup); }
            }
            try { Files.deleteIfExists(target); } catch (IOException cleanup) { log.warn("File cleanup failed for {}", id, cleanup); }
            if (e instanceof ResponseStatusException status) throw status;
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "文件上传或索引失败", e);
        }
    }

    public synchronized void delete(String id) {
        List<StoredFile> found = jdbc.query(
                "SELECT id, file_name, stored_name, extension, uploaded_at FROM knowledge_file WHERE id = ?",
                (rs, n) -> new StoredFile(new FileInfo(rs.getString("id"), rs.getString("file_name"),
                        rs.getTimestamp("uploaded_at").toLocalDateTime(), rs.getString("extension")),
                        rs.getString("stored_name")), id);
        if (found.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "文件不存在");
        StoredFile item = found.get(0);
        Path path = directory.resolve(item.storedName()).normalize();
        if (!path.getParent().equals(directory)) throw new IllegalStateException("Invalid stored file path");
        removeVectors(id);
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "本地文件删除失败，请重试", e);
        }
        jdbc.update("DELETE FROM knowledge_file WHERE id = ?", id);
    }

    private void removeVectors(String id) {
        store.removeAll(MetadataFilterBuilder.metadataKey("file_id").isEqualTo(id));
    }

    private String extract(Path path, String extension) throws IOException {
        return switch (extension) {
            case "txt", "md" -> Files.readString(path, StandardCharsets.UTF_8);
            case "pdf" -> {
                try (var pdf = Loader.loadPDF(path.toFile())) {
                    yield new PDFTextStripper().getText(pdf);
                }
            }
            case "docx" -> {
                try (InputStream input = Files.newInputStream(path);
                     XWPFDocument document = new XWPFDocument(input);
                     XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
                    yield extractor.getText();
                }
            }
            default -> throw bad("不支持的文件格式");
        };
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
