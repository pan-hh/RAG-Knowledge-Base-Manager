# RAG Knowledge Base Manager

企业级 RAG 知识库文档入库系统，提供从 PDF 上传到向量存储 + 全文索引的完整链路。

## 系统架构

```mermaid
flowchart TB
    subgraph Input
        PDF[PDF File]
    end

    subgraph Core["Ingestion Pipeline"]
        Parser[PDF Parser<br/>Apache PDFBox]
        Cleaner[Text Cleaner<br/>DefaultTextCleaner]
        Splitter[Chunk Splitter<br/>Fixed / Overlap]
        Embedding[Embedding Service<br/>Mock / OpenAI / ...]
    end

    subgraph Storage["Storage Layer"]
        Milvus[(Milvus<br/>Vector DB)]
        ES[(Elasticsearch<br/>Full-Text Index)]
    end

    PDF --> Parser
    Parser --> Cleaner
    Cleaner --> Splitter
    Splitter --> Embedding
    Embedding --> Milvus
    Embedding --> ES

    style Parser fill:#e1f5fe
    style Cleaner fill:#e1f5fe
    style Splitter fill:#e1f5fe
    style Embedding fill:#e1f5fe
    style Milvus fill:#f3e5f5
    style ES fill:#f3e5f5
```

## 数据流

```mermaid
sequenceDiagram
    participant C as Client
    participant Ctrl as DocumentController
    participant Pipe as IngestionPipelineService
    participant Parser as PdfParser
    participant Cleaner as TextCleaner
    participant Splitter as ChunkSplitter
    participant Embed as EmbeddingService
    participant Milvus as VectorStore
    participant ES as SearchIndexer

    C->>Ctrl: POST /api/documents/ingest (file.pdf)
    Ctrl->>Pipe: ingest(file)

    Note over Pipe,Parser: Step 1/6
    Pipe->>Parser: parse(documentId, inputStream)
    Parser-->>Pipe: ParseResult (pages, text)

    Note over Pipe,Cleaner: Step 2/6
    Pipe->>Cleaner: cleanPages(pages)
    Cleaner-->>Pipe: List<String> cleaned

    Note over Pipe,Splitter: Step 3/6
    Pipe->>Splitter: splitPages(documentId, pages, size, overlap)
    Splitter-->>Pipe: List<Chunk>

    Note over Pipe,Embed: Step 4/6
    Pipe->>Embed: embedBatch(requests)
    Embed-->>Pipe: List<EmbeddingResponse>

    Note over Pipe,Milvus: Step 5/6
    Pipe->>Milvus: insert(records)
    Milvus-->>Pipe: ok

    Note over Pipe,ES: Step 6/6
    Pipe->>ES: indexChunks(chunks)
    ES-->>Pipe: ok

    Pipe-->>Ctrl: IngestionResult
    Ctrl-->>C: 200 OK + result
```

## 技术栈

| 组件 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 17 |
| 框架 | Spring Boot | 3.5.14 |
| 构建 | Maven | 3.9+ |
| PDF 解析 | Apache PDFBox | 3.0.7 |
| 向量数据库 | Milvus | (JDK SDK 2.6.6) |
| 全文搜索引擎 | Elasticsearch | 8.17.4 |
| 嵌入向量 | EmbeddingService (接口) | Mock 实现 128 维 |

## 模块说明

| 包 | 职责 |
|----|------|
| `parser` | PDF 文本提取（PDFBox） |
| `cleaner` | 文本清洗（去乱码、合并断行、保留段落） |
| `chunk` | Chunk 切分策略（Fixed、Overlap，预留 Markdown/Semantic） |
| `embedding` | 向量化接口 + Mock 实现 |
| `vector` | 向量存储接口 + Milvus 实现 |
| `search` | 全文索引接口 + Elasticsearch 实现 |
| `service` | 入库链路编排 |
| `controller` | REST API |
| `config` | Milvus/ES 客户端配置 |
| `model` | 领域模型 |
| `exception` | 异常体系 |
| `util` | 文本工具类 |

## 项目目录

```
RAG Knowledge Base Manager/
├── pom.xml
├── maven-settings.xml
├── README.md
├── push-to-github.bat
├── src/main/java/com/rag/kbmanager/
│   ├── KnowledgeBaseManagerApplication.java
│   ├── config/
│   │   ├── MilvusConfig.java
│   │   └── ElasticsearchConfig.java
│   ├── controller/
│   │   └── DocumentController.java
│   ├── service/
│   │   └── IngestionPipelineService.java
│   ├── parser/
│   │   ├── PdfParser.java
│   │   └── impl/PdfBoxParser.java
│   ├── cleaner/
│   │   ├── TextCleaner.java
│   │   └── impl/DefaultTextCleaner.java
│   ├── chunk/
│   │   ├── ChunkSplitter.java
│   │   ├── model/Chunk.java
│   │   └── impl/
│   │       ├── FixedChunkSplitter.java
│   │       └── OverlapChunkSplitter.java
│   ├── embedding/
│   │   ├── EmbeddingService.java
│   │   ├── model/{EmbeddingRequest,EmbeddingResponse}.java
│   │   └── impl/MockEmbeddingService.java
│   ├── vector/
│   │   ├── VectorStore.java
│   │   ├── model/VectorRecord.java
│   │   └── impl/MilvusVectorStore.java
│   ├── search/
│   │   ├── SearchIndexer.java
│   │   └── impl/ElasticsearchIndexer.java
│   ├── model/
│   │   ├── Document.java
│   │   ├── ParseResult.java
│   │   ├── ParsedPage.java
│   │   └── IngestionResult.java
│   ├── exception/
│   │   ├── PdfParsingException.java
│   │   ├── TextCleaningException.java
│   │   ├── ChunkingException.java
│   │   ├── EmbeddingException.java
│   │   ├── VectorStoreException.java
│   │   └── SearchIndexException.java
│   └── util/
│       └── TextUtils.java
└── src/main/resources/
    ├── application.yml
    └── application-dev.yml
```

## 启动方式

### 前置条件

- JDK 17+
- Maven 3.9+
- Milvus 2.x（可选 — 未连接时初始化阶段会报错）
- Elasticsearch 8.x（可选 — 未连接时初始化阶段会报错）

### 启动

```bash
# 1. 编译
mvn compile -s maven-settings.xml

# 2. 启动（需要 Milvus + ES 运行中）
mvn spring-boot:run -s maven-settings.xml
```

启动后服务监听 `http://localhost:8080`。

## 配置说明

所有配置集中在 `application.yml`：

### 通用

```yaml
server:
  port: 8080
spring:
  servlet:
    multipart:
      max-file-size: 100MB
      max-request-size: 100MB
```

### Milvus 配置

```yaml
milvus:
  host: localhost
  port: 19530
  collection:
    name: knowledge_chunks    # Collection 名称
    dimension: 128            # 向量维度
    index-type: IVF_FLAT      # 索引类型
    nlist: 128                # 索引参数
```

### Elasticsearch 配置

```yaml
elasticsearch:
  uris: http://localhost:9200
  index:
    name: knowledge_chunks    # 索引名称
```

### Chunk 配置

```yaml
chunk:
  strategy: overlap           # fixed | overlap (预留: markdown | parent-child | semantic)
  size: 512                   # 每块字符数
  overlap: 128                # 重叠字符数 (overlap 策略时生效)
```

### Embedding 配置

```yaml
embedding:
  type: mock                  # mock (预留: openai | dashscope | bge | ollama | huggingface)
  dimension: 128
```

## API 文档

### 1. 上传并解析 PDF

```
POST /api/documents/upload
Content-Type: multipart/form-data

Parameters:
  file: PDF 文件 (required)
```

**示例请求：**

```bash
curl -X POST http://localhost:8080/api/documents/upload \
  -F "file=@document.pdf"
```

**示例响应 (200)：**

```json
{
  "documentId": "a1b2c3d4-...",
  "originalFileName": "document.pdf",
  "pageCount": 5,
  "fileSize": 123456,
  "uploadTime": "2026-07-17T10:30:00"
}
```

**错误响应 (422)：**

```json
{
  "error": "Failed to parse PDF: ..."
}
```

### 2. 完整入库（解析 + 清洗 + 切分 + Embedding + Milvus + ES）

```
POST /api/documents/ingest
Content-Type: multipart/form-data

Parameters:
  file: PDF 文件 (required)
```

**示例请求：**

```bash
curl -X POST http://localhost:8080/api/documents/ingest \
  -F "file=@document.pdf"
```

**示例响应 (200 — 成功)：**

```json
{
  "documentId": "a1b2c3d4-...",
  "pageCount": 5,
  "chunkCount": 24,
  "status": "SUCCESS",
  "totalProcessingTimeMs": 1842,
  "details": {
    "parseTimeMs": 320,
    "cleanTimeMs": 12,
    "chunkTimeMs": 8,
    "embedTimeMs": 48,
    "milvusTimeMs": 560,
    "esTimeMs": 894
  }
}
```

**示例响应 (500 — 失败)：**

```json
{
  "documentId": "a1b2c3d4-...",
  "pageCount": 0,
  "chunkCount": 0,
  "status": "FAILED",
  "totalProcessingTimeMs": 340,
  "details": {
    "error": "PdfParsingException: Failed to parse PDF: ..."
  }
}
```

### 3. 查询文档信息

```
GET /api/documents/{documentId}
```

**示例请求：**

```bash
curl http://localhost:8080/api/documents/a1b2c3d4-...
```

**示例响应 (200)：**

```json
{
  "documentId": "a1b2c3d4-...",
  "originalFileName": "document.pdf",
  "fileSize": 123456,
  "pageCount": 5,
  "contentType": "application/pdf",
  "uploadTime": "2026-07-17T10:30:00"
}
```

## 扩展 Embedding 实现

只需添加新类实现 `EmbeddingService` 接口，然后在 `application.yml` 中切换 `embedding.type`：

```java
@Component
@ConditionalOnProperty(name = "embedding.type", havingValue = "openai")
public class OpenAIEmbeddingService implements EmbeddingService {
    // ...
}
```

```yaml
embedding:
  type: openai
  openai:
    api-key: sk-...
    model: text-embedding-3-small
```

## 扩展 Chunk 策略

实现 `ChunkSplitter` 接口并注册为 Spring Bean：

```java
@Component
public class MarkdownChunkSplitter implements ChunkSplitter {
    @Override
    public String getStrategyName() { return "markdown"; }
    // ...
}
```

```yaml
chunk:
  strategy: markdown
```

## 后续扩展方向

- [ ] **真实 Embedding**：集成 OpenAI / DashScope / BGE / Ollama / HuggingFace
- [ ] **Parent-Child Chunk**：父块检索 + 子块提交策略
- [ ] **Semantic Chunk**：基于语义边界的智能切分
- [ ] **Milvus + ES 混合检索**：向量相似度 + 全文检索的混合排序
- [ ] **异步入库**：大型 PDF 后台入库 + WebSocket 进度推送
- [ ] **文档管理**：文档列表、删除、重新入库
- [ ] **持久化存储**：用 PostgreSQL / MySQL 替代内存 DocumentStore
- [ ] **RBAC 权限**：多租户文档隔离
- [ ] **OpenAPI / Swagger**：自动生成 API 文档
- [ ] **Docker Compose**：一键启动 Milvus + ES + Application
- [ ] **单元测试 + 集成测试**：覆盖核心链路

---

> Built with Spring Boot 3.5 + Java 17
