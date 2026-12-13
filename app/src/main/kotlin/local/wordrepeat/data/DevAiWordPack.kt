package local.wordrepeat.data

/**
 * 默认词包：先练高频 AI / 开发口语，约 20 个。
 * 关联短语请自己在单词管理里补充。
 */
object DevAiWordPack
{
    const val Title = "AI / 开发起步"

    val Words: List<String> = listOf(
        "agent",
        "prompt",
        "context",
        "token",
        "embedding",
        "retrieval",
        "RAG",
        "hallucination",
        "inference",
        "latency",
        "streaming",
        "orchestration",
        "tool calling",
        "MCP",
        "copilot",
        "architecture",
        "trade-off",
        "refactor",
        "deployment",
        "observability",
    )

    fun AsImportText(): String
    {
        return Words.joinToString(separator = "\n")
    }

    fun Count(): Int
    {
        return Words.size
    }
}
