fun recibirString(): String {
    while (true) {
        try {
            print("Enter a string: ")
            val input = readLine() ?: throw IllegalArgumentException("Input cannot be empty")
            return input;
        } catch (e: IllegalArgumentException) {
            println("Error: ${e.message}. Please try again.")
        } catch (e: Exception) {
            println("Unexpected error: ${e.message}")
        }
    }
}
