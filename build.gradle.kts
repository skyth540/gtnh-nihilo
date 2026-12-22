
plugins {
    id("com.gtnewhorizons.gtnhconvention")
}

// Optional quest book (Config "questBook"): the pack's reworked BetterQuesting default quests, packed into the jar
// without what only the pack has.
val questTool = file("../tools/apply_quests.py")
val questFolder = layout.buildDirectory.dir("questbook-public")
val publicQuestBook by tasks.registering(Exec::class) {
    enabled = questTool.exists()
    inputs.files(fileTree("../tools") { include("apply_quests.py", "quest_public.json", "quest_changes/**") })
    inputs.files(fileTree("../.minecraft/config/betterquesting/DefaultQuests"))
    outputs.dir(questFolder)
    commandLine("python", "-I", questTool.path, "--public", questFolder.get().asFile.path)
}
val packQuestBook by tasks.registering(Zip::class) {
    dependsOn(publicQuestBook)
    from(questFolder)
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
