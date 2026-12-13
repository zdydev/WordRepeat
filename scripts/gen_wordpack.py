# -*- coding: utf-8 -*-
from pathlib import Path

words = [
    # AI / ML
    "agent", "prompt", "context", "token", "embedding", "retrieval", "RAG",
    "hallucination", "inference", "latency", "streaming", "orchestration",
    "tool calling", "MCP", "copilot", "fine-tuning", "pretraining",
    "transformer", "attention", "dataset", "benchmark", "evaluation",
    "multimodal", "alignment", "temperature", "checkpoint",
    "vector database", "semantic search",
    # Architecture
    "architecture", "trade-off", "refactor", "abstraction", "encapsulation",
    "polymorphism", "inheritance", "interface", "implementation", "dependency",
    "coupling", "cohesion", "modularity", "scalability", "availability",
    "reliability", "consistency", "idempotent", "stateless", "stateful",
    "middleware", "gateway", "load balancer", "reverse proxy", "service mesh",
    "microservice", "monolith", "event-driven", "message queue",
    "publish subscribe", "circuit breaker", "rate limiting", "backpressure",
    "throttle", "debounce", "retry", "timeout", "fallback", "feature flag",
    "design pattern", "singleton", "factory", "observer", "strategy",
    # Coding
    "algorithm", "complexity", "recursion", "iteration", "concurrency",
    "parallelism", "deadlock", "race condition", "mutex", "semaphore",
    "thread", "process", "coroutine", "async", "await", "callback",
    "promise", "future", "compiler", "interpreter", "runtime", "bytecode",
    "garbage collection", "memory leak", "stack", "heap", "pointer",
    "reference", "immutable", "mutable", "serialization", "deserialization",
    "schema", "validation", "sanitize", "parse", "encode", "decode",
    "hash", "checksum",
    # Network
    "protocol", "TCP", "UDP", "HTTP", "HTTPS", "WebSocket", "REST",
    "GraphQL", "gRPC", "API", "endpoint", "payload", "header", "cookie",
    "session", "JWT", "OAuth", "CORS", "DNS", "CDN", "TLS", "SSL",
    "firewall", "proxy", "bandwidth", "throughput", "packet", "handshake",
    # Data
    "database", "SQL", "NoSQL", "index", "transaction", "ACID",
    "replication", "sharding", "partition", "cache", "Redis", "MongoDB",
    "PostgreSQL", "migration", "ORM", "query", "join", "normalization",
    "denormalization", "backup", "snapshot",
    # DevOps
    "deployment", "observability", "monitoring", "logging", "tracing",
    "metrics", "alert", "incident", "rollback", "canary", "blue-green",
    "continuous integration", "continuous delivery", "pipeline", "container",
    "Docker", "Kubernetes", "infrastructure", "provisioning", "terraform",
    "serverless", "virtual machine", "cloud", "region", "availability zone",
    "autoscaling", "artifact", "registry", "secret", "config", "environment",
    # Security
    "authentication", "authorization", "encryption", "decryption",
    "vulnerability", "exploit", "penetration test", "zero trust",
    "least privilege", "sandbox", "certificate",
    # Frontend / QA
    "frontend", "backend", "fullstack", "responsive", "accessibility",
    "component", "state management", "rendering", "hydration", "bundle",
    "lazy loading", "pagination", "wireframe", "prototype", "regression",
    "unit test", "integration test", "end-to-end", "mock", "stub",
    "fixture", "coverage",
    # Process
    "repository", "commit", "branch", "merge", "rebase", "pull request",
    "code review", "changelog", "release", "hotfix", "sprint", "backlog",
    "standup", "retrospective", "roadmap", "milestone", "stakeholder",
    "requirement", "specification", "tech debt", "legacy", "onboarding",
    "handoff", "ownership", "SLA", "SLO", "error budget", "postmortem",
    "root cause", "workaround", "reproducible", "debug", "profile",
    "bottleneck", "optimization", "performance", "maintainability",
    "extensibility", "compatibility", "interoperability",
]

# de-dupe case-insensitive, keep first spelling
seen = set()
unique = []
for w in words:
    key = w.lower()
    if key not in seen:
        seen.add(key)
        unique.append(w)

# trim / pad to 200
extra = [
    "framework", "library", "SDK", "CLI", "IDE", "operating system",
    "kernel", "filesystem", "permission", "daemon", "cron", "batch",
    "scheduler", "workload", "capacity", "quota", "namespace", "cluster",
    "node", "pod", "replica", "ingress", "egress", "sidecar", "webhook",
    "cold start", "hot reload", "source map", "minification", "tree shaking",
    "polyfill", "transpiler", "linter", "formatter", "static analysis",
    "exception", "stack trace", "breakpoint", "assertion", "side effect",
    "pure function", "closure", "lambda", "generics", "type inference",
    "null safety", "optional", "nullable", "overflow", "underflow",
]
for w in extra:
    key = w.lower()
    if key not in seen:
        seen.add(key)
        unique.append(w)
    if len(unique) >= 200:
        break

unique = unique[:200]
assert len(unique) == 200, len(unique)

kt_lines = ['        "%s",' % w for w in unique]
kt = '''package local.wordrepeat.data

/**
 * 默认词包：计算机 / 软件开发口语高频词，约 200 个。
 * 关联短语请自己在单词管理里补充。
 */
object DevAiWordPack
{
    const val Title = "计算机起步"

    val Words: List<String> = listOf(
%s
    )

    fun AsImportText(): String
    {
        return Words.joinToString(separator = "\\n")
    }

    fun Count(): Int
    {
        return Words.size
    }
}
''' % ("\n".join(kt_lines))

root = Path(r"D:\Personal\WordRepeat")
(root / "app/src/main/kotlin/local/wordrepeat/data/DevAiWordPack.kt").write_text(kt, encoding="utf-8")
txt = "# 计算机起步词包（默认约 200 个，与 App 内置一致）\n" + "\n".join(unique) + "\n"
(root / "docs/ai-dev-wordpack.txt").write_text(txt, encoding="utf-8")
print("wrote", len(unique), "words")
