
plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

// Optional quest book (Config "questBook"): the pack's reworked BetterQuesting default quests, packed into the jar.
val questFolder = file("../.minecraft/config/betterquesting/DefaultQuests")
val packQuestBook by tasks.registering(Zip::class) {
    from(questFolder) { into("DefaultQuests") }
    archiveFileName.set("questbook.zip")
    destinationDirectory.set(layout.buildDirectory.dir("questbook"))
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}
tasks.named<ProcessResources>("processResources") {
    dependsOn(packQuestBook)
    from(layout.buildDirectory.dir("questbook")) { into("assets/gtnhnihilo") }
    from("CREDITS.txt") // the texture licences that differ from the code's
}
