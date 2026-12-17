tasks.register("integrationTest") {
    doLast {
        println("Starting " + path)
        Thread.sleep(80000)
        println("Finished " + path)
    }
}
