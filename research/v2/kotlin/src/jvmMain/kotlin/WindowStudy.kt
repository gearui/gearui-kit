fun main(args: Array<String>) {
    val cases = java.io.File(args.single()).readLines().drop(1)
    check(cases.isNotEmpty())
    for (row in cases) {
        val values = row.split(',').drop(1).map(String::toInt)
        val (width, left, right, direction) = values
        val actual = arrange(width, left, right, direction == 1)
        val list = actual.list ?: Pane(-1, 0)
        check(listOf(list.x, list.width, actual.detail.x, actual.detail.width) == values.drop(4)) {
            "$row produced $actual"
        }
    }
    println("Passed ${cases.size} window cases")
}
