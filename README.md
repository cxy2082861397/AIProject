# AIProject
# AI 问答小助手

Vue 3 前端与 ai-help 后端配合使用。聊天页通过 SSE 接收回答，知识库页通过 Axios 管理文件。

## 启动

1. 启动 MySQL 和 ChromaDB。创建 MySQL 数据库 `ai_help`，或者在 `MYSQL_URL` 中指定已有数据库。应用启动时执行后端的 `src/main/resources/schema.sql`，创建 `knowledge_file` 表。数据库账号需要建表权限。
2. 在 ai-help 后端配置 MySQL、Chroma 和模型所需环境变量。在 Windows PowerShell 中可以使用以下形式，替换实际值。

```powershell
$env:MYSQL_URL = "jdbc:mysql://127.0.0.1:3306/ai_help?serverTimezone=Asia/Shanghai"
$env:MYSQL_USERNAME = "你的数据库用户名"
$env:MYSQL_PASSWORD = "你的数据库密码"
$env:CHROMA_BASE_URL = "http://127.0.0.1:8000"
$env:DASHSCOPE_API_KEY = "你的百炼 API Key"
```

BigModel MCP 使用 Streamable HTTP 连接智谱网页搜索服务。后端从 `application-test.yml` 的 `bigmodel.api-key` 读取密钥，并通过 Authorization 请求头传递。

```yaml
bigmodel:
  api-key: ${BIGMODEL_API_KEY}
```

在启动后端的 PowerShell 窗口设置密钥，替换为你的智谱 API Key。

```powershell
$env:BIGMODEL_API_KEY = "你的智谱 API Key"
```

当前 MCP 地址为 `https://open.bigmodel.cn/api/mcp/web_search_prime/mcp`，配置位于后端 `McpConfig.java`。

后端默认将上传文件保存到工作目录下的 `src/main/resources/docs`，可通过 `KNOWLEDGE_DIRECTORY` 指定持久化目录。确保进程有该目录的读写权限。

3. 在 ai-help 目录运行后端。

```powershell
.\mvnw.cmd spring-boot:run
```

4. 在 ai-help-antd 目录运行前端。

```powershell
npm install
npm run dev
```

打开终端显示的 Vite 地址，通常为 http://localhost:5173。开发服务器将 `/api` 转发到 `http://localhost:8081`。如果前后端部署在不同机器，调整 `vite.config.js` 的代理目标。静态部署时可以在构建前设置 `VITE_API_BASE` 为可访问的后端 API 前缀，或配置同源反向代理。

## 文件管理

支持 UTF-8 TXT、Markdown、可提取文本的 PDF 和 DOCX，每个文件最大 20 MB。上传后保存本地文件、写入 Chroma 向量并记录 MySQL 元数据。文件名需要唯一。删除会移除对应向量、本地文件和数据库记录。

已有的旧版 Chroma 数据和原目录文件不会自动生成 MySQL 记录。需要在知识库页面重新上传需要管理的资料。重新上传前请处理旧索引，避免重复检索。扫描版 PDF 需要先进行 OCR。

文件系统、MySQL 和 Chroma 之间没有跨系统事务。上传失败时服务会尝试清理已写入的数据。删除失败时可重试，异常中断后需要检查三处数据是否一致。

## 接口

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | /api/ai/chat?memoryId=...&message=... | SSE 聊天 |
| GET | /api/knowledge/files?name=...&page=1 | 按名称模糊查询，每页 20 条 |
| POST | /api/knowledge/files | multipart 文件字段 `file` |
| DELETE | /api/knowledge/files/{id} | 删除文件及索引 |
