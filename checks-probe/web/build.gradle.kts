tasks.register("bundle") {
    doLast {
        println("Starting " + path)
        Thread.sleep(40000)
        println("Finished " + path)
    }
}
