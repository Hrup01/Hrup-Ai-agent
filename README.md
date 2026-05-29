# HRUP AI Agent - AI 智能健身助手

HRUP AI Agent 是一个基于 Spring Boot、Spring AI、DashScope、RAG 知识库、工具调用 Agent 和 Vue3 前端构建的 AI 智能健身助手项目。

项目目标是为用户提供统一的智能健身对话入口：简单健身知识问答走 RAG 检索，复杂任务走 Manus Agent，涉及联网搜索、文件保存、PDF 生成、网页抓取、资源下载等动作时由 Agent 自主调用工具完成。

## 当前状态

已完成：

- AI 智能健身助手后端基础服务
- DashScope 大模型接入
- 基于 Spring AI 的 ChatClient 对话能力
- 文件型会话记忆
- 本地 Markdown 健身知识库加载
- SimpleVectorStore / PgVector 向量检索配置
- RAG 健身知识问答
- Manus Agent 嵌入健身助手
- 工具调用能力：搜索、网页抓取、文件读写、PDF 生成、资源下载、终端命令、终止工具
- Agent 循环检测机制
- 统一 SSE 聊天接口
- Vue3 前端聊天室页面
- 前端 PC、平板、手机响应式适配

未完成：

- MCP 服务功能仍有一部分未开发完成
- Prompt 提示词优化工程仍未开发完成
- Agent 路由策略仍是轻量规则判断，后续可升级为模型意图识别
- 前端暂未加入用户登录、历史会话列表和消息持久化展示

## 技术栈

后端：

- Java 21
- Spring Boot 3.4.7
- Spring AI 1.0.0
- Spring AI Alibaba DashScope
- DashScope Qwen 模型
- PgVector / SimpleVectorStore
- Spring AI Tool Calling
- Spring MVC SSE
- iText PDF
- Hutool
- Jsoup
- Knife4j / OpenAPI

前端：

- Vue 3
- Vite
- Vue Router
- Axios
- EventSource SSE

## 项目结构

```text
.
├── frontend/                         # Vue3 前端项目
│   ├── src/
│   │   ├── api/client.js             # Axios 实例和 SSE URL 构造
│   │   ├── assets/ai-avatar.svg      # AI 默认头像
│   │   ├── views/HomeView.vue        # 首页
│   │   ├── views/ChatView.vue        # 聊天页
│   │   ├── App.vue
│   │   ├── main.js
│   │   └── styles.css
│   ├── package.json
│   └── vite.config.js
├── src/main/java/com/hrup/hrupaiagent/
│   ├── agent/model/                  # Agent 抽象、ReAct、ToolCall、HrupManus
│   ├── app/ExerciseApp.java          # 健身助手应用编排
│   ├── controller/AiController.java  # AI 对话接口
│   ├── rag/                          # 文档加载和向量库配置
│   ├── tool/                         # 工具注册和工具实现
│   ├── chatmemory/                   # 文件会话记忆
│   ├── storage/                      # 文件对象存储
│   └── comment/                      # 通用配置、异常、返回结果
├── src/main/resources/
│   ├── document/                     # 健身知识库 Markdown
│   ├── application.yml
│   ├── application-local.yml         # 本地私有配置，默认被忽略
│   └── mcp-servers.json              # MCP 服务配置，默认被忽略
└── pom.xml
```

## 核心运行流程

前端只调用统一 SSE 接口：

```http
GET /api/ai/exercise_app/chat/unified/sse/emitter?message=xxx&chatId=xxx
```

后端内部由 `ExerciseApp#doChatUnifiedStream` 决定执行路径：

```text
用户消息
  ↓
统一 SSE 接口 AiController
  ↓
ExerciseApp 路由判断
  ├─ 简单健身知识问答 → RAG 检索 → 流式返回
  └─ 执行动作 / 复杂任务 → HrupManus Agent → 自主调用工具 → 分步 SSE 返回
```

### RAG 路径

适用于：

- 训练动作怎么做
- 增肌、减脂、恢复建议
- 健身基础知识问答
- 居家训练建议

相关代码：

- `ExerciseApp#doChatWithRag`
- `ExerciseApp#doChatWithRagStream`
- `ExerciseAppVectorStoreConfig`
- `ExerciseAppDocumentLoader`

### Agent + Tools 路径

适用于：

- 生成训练计划
- 生成 PDF 报告
- 下载图片或资源
- 联网搜索最新信息
- 抓取网页内容
- 保存用户资料或计划文件
- 执行多步骤复杂任务

相关代码：

- `HrupManus`
- `BaseAgent`
- `ReActAgent`
- `ToolCallAgent`
- `ToolRegistration`

### Agent 使用知识库

项目新增了 `FitnessKnowledgeTool`，将健身知识库检索能力注册为 Agent 工具。

这意味着复杂任务进入 Manus Agent 后，Agent 也可以主动调用：

```text
searchFitnessKnowledge
```

先检索健身知识库，再结合工具执行和模型推理生成最终结果。

## 后端接口

后端服务默认端口：

```text
http://localhost:8080
```

服务上下文路径：

```text
/api
```

### 统一推荐接口

```http
GET /api/ai/exercise_app/chat/unified/sse/emitter
```

参数：

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| message | string | 是 | 用户输入内容 |
| chatId | string | 是 | 会话 ID |

示例：

```http
http://localhost:8080/api/ai/exercise_app/chat/unified/sse/emitter?message=帮我制定一周练背计划&chatId=demo-001
```

### 兼容保留接口

普通聊天流式接口：

```http
GET /api/ai/exercise_app/chat/sse/emitter
```

Manus Agent 流式接口：

```http
GET /api/ai/exercise_app/agent/chat/sse/emitter
```

前端新功能建议只使用统一接口。

## 后端运行

### 环境要求

- JDK 21
- Maven 3.9+
- PostgreSQL，使用 PgVector 时需要
- DashScope API Key

### 配置环境变量

```bash
DASHSCOPE_API_KEY=你的 DashScope API Key
```

如需联网搜索：

```bash
search-api.api-key=你的 SearchAPI Key
```

本地私有配置建议放在：

```text
src/main/resources/application-local.yml
```

该文件默认不提交到 Git。

### 启动后端

```bash
mvn spring-boot:run
```

### 编译验证

```bash
mvn -DskipTests compile
```

## 前端运行

进入前端目录：

```bash
cd frontend
```

安装依赖：

```bash
npm install
```

启动开发服务：

```bash
npm run dev
```

默认访问：

```text
http://localhost:5173
```

生产构建：

```bash
npm run build
```

前端默认 API 前缀配置在：

```text
frontend/.env.development
```

当前值：

```text
VITE_API_BASE_URL=/api
```

Vite 代理会将 `/api` 转发到 `http://localhost:8080`。

## 工具列表

当前 Agent 可用工具：

| 工具 | 说明 |
| --- | --- |
| FitnessKnowledgeTool | 检索健身知识库 |
| FileOperationTool | 读取和写入文件 |
| PDFGenerationTool | 生成 PDF 并返回访问地址 |
| ResourceDownloadTool | 下载网络资源 |
| TerminalOperationTool | 执行终端命令 |
| WebScrapingTool | 抓取网页内容 |
| WebSearchTool | 联网搜索 |
| TerminateTool | 主动结束任务 |

## Agent 循环检测

`ToolCallAgent` 中已加入循环检测机制。

当 Agent 连续多次产生完全相同的工具调用签名时，会自动终止任务，避免陷入无限工具调用循环。

当前策略：

```text
连续 3 次相同工具调用 → 自动终止
```

## 前端说明

前端页面包括：

- 首页：进入 AI 智能健身助手
- 聊天页：展示用户和 AI 对话
- 自动生成 `chatId`
- 用户消息显示在右侧
- AI 消息显示在左侧
- AI 消息带默认头像
- 通过 SSE 实时接收后端输出
- 每次 SSE 分片后自动增加空行，适配后端按步骤返回的输出格式

浏览器端 SSE 使用原生 `EventSource`。Axios 已配置为普通 HTTP 请求库，但浏览器端 Axios 不适合稳定读取 `text/event-stream` 增量流。

## 尚未完成的功能

### MCP 服务功能未完全完成

当前项目已经引入 Spring AI MCP Client 相关依赖，并预留了：

- `mcp-servers.json`
- `ToolCallbackProvider`
- `ExerciseApp#doChatWithMCP`

但 MCP 服务能力仍未完整工程化，待完成事项包括：

- MCP Server 配置规范化
- MCP 工具统一注册和动态发现
- MCP 工具与本地工具的冲突处理
- MCP 工具调用日志和错误兜底
- MCP 工具接入统一聊天入口
- MCP 服务可用性检测
- MCP 工具调用权限控制

### Prompt 提示词优化工程未完成

当前 Prompt 主要以代码内字符串和 `system_prompt.txt` 为主，还没有形成完整的 Prompt 工程体系。

待完成事项包括：

- 健身助手系统 Prompt 分层设计
- Agent Prompt、RAG Prompt、工具调用 Prompt 分离
- Prompt 模板参数化
- Prompt 版本管理
- Prompt A/B 测试
- Prompt 效果评估集
- 常见健身场景的 Few-shot 示例
- 安全边界提示，例如医疗风险、伤病建议、未成年人训练建议
- 中文输出风格统一
- 工具调用后结果总结 Prompt 优化

## 后续建议

优先级建议：

1. 完善 Prompt 工程，让 RAG、Agent、工具调用的输出风格更稳定。
2. 将 MCP 工具纳入统一聊天入口。
3. 将当前规则路由升级为模型意图识别或可配置路由策略。
4. 增加用户会话历史管理。
5. 为 Agent 工具调用增加审计日志和用户确认机制。
6. 增加端到端测试，覆盖 RAG、Agent、SSE 和前端聊天流程。
