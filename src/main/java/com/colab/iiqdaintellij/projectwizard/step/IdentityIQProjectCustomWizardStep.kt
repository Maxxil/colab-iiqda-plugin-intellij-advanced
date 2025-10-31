package com.colab.iiqdaintellij.projectwizard.step

import com.colab.iiqdaintellij.utils.IIQPreferenceConstants
import com.intellij.ide.wizard.AbstractNewProjectWizardStep
import com.intellij.ide.wizard.NewProjectWizardStep
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.module.ModuleManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ModifiableRootModel
import com.intellij.openapi.roots.ModuleRootManager
import com.intellij.openapi.roots.libraries.LibraryTablesRegistrar
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.bindText
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.file.*
import java.util.*
import java.util.concurrent.BlockingQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import com.intellij.ui.dsl.builder.Panel


class IdentityIQProjectCustomWizardStep( parent: NewProjectWizardStep) :
    AbstractNewProjectWizardStep(parent) {

    private var projectName: String = ""
    private var path: String = System.getProperty("user.home") + "/IdeaProjects"
    private var createStdFile: Boolean = false
    private var projectPath: Path = Paths.get("");
    private var iiqUrl: String = "http://localhost:8080/identityiq"
    private var username: String = "spadmin"
    private var password: String = "admin"
    private var debugTransportName: String = "dt_socket"
    private var debugPort = "8000"
    private var webInfPath = ""
    private var foldersAndSubfoldersName = mapOf<String, Array<String>>(
        "config" to arrayOf<String>("Application", "LocalizedAttribute", "Rule", "TaskDefinition", "TaskSchedule","ExtendedObjectModel"),
        "src" to arrayOf<String>("main"),
        "src/main/java" to arrayOf<String>(),
        "src/main/resources" to arrayOf()
    )

    override fun setupProject(project: Project) {
        super.setupProject(project)
        ProgressManager.getInstance().run(object : Task.Modal(project, "Creating IdentityIQ Project...", false){
            override fun run(indicator: ProgressIndicator) {
                indicator.text = "Creating project structure..."
                indicator.isIndeterminate = false
                projectPath = Paths.get(project.basePath.toString())
                createForlders()

                indicator.text = "Copying templates..."
                indicator.isIndeterminate = false
                indicator.fraction = 0.1
                copyTemplates()

                indicator.text = "Copying templates..."
                indicator.isIndeterminate = false
                indicator.fraction = 0.2
                createDefaultProperties()

                indicator.text = "Creating readme file..."
                indicator.isIndeterminate = false
                indicator.fraction = 0.3
                createReadmeFile()

                indicator.text = "Creating DTD file..."
                indicator.isIndeterminate = false
                indicator.fraction = 0.3
                createDTDFile(project)

                if(createStdFile) {
                    indicator.text = "Importing Identity IQ libraries..."
                    indicator.isIndeterminate = false
                    indicator.fraction = 0.7
                    setDirectoryAsModule(project)
                }
                indicator.text = "Finalizing..."
                indicator.isIndeterminate = false
                indicator.fraction = 1.0
            }
        })
    }

    override fun setupUI(builder: Panel) {
        builder.group("Configuration du projet") {

            row("IIQ URL:"){
                textField()
                    .bindText(::iiqUrl)
                    .align(AlignX.FILL)
                    .validationOnInput { component ->
                        if (component.text.isNullOrBlank()) {
                            error("IIQ URL is required.")
                        } else null
                    }.validationOnApply { component ->
                        if (component.text.isNullOrBlank()) {
                            error("IIQ URL is required.")
                        } else null
                    }
            }
            row("Username:"){
                textField()
                    .bindText(::username)
                    .align(AlignX.FILL)
                    .validationOnInput { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Username is required.")
                        } else null
                    }.validationOnApply { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Username is required.")
                        } else null
                    }
            }
            row("Password:"){
                textField()
                    .bindText(::password)
                    .align(AlignX.FILL)
                    .validationOnInput { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Password is required.")
                        } else null
                    }.validationOnApply { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Password is required.")
                        } else null
                    }
            }
            row("Debug transport name:"){
                textField()
                    .bindText(::debugTransportName)
                    .align(AlignX.FILL)
                    .validationOnInput { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Debug transport name is required.")
                        } else null
                    }.validationOnApply { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Debug transport name is required.")
                        } else null
                    }
            }
            row("Debug transport port:"){
                textField()
                    .bindText(::debugPort)
                    .align(AlignX.FILL)
                    .validationOnInput { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Debug transport port is required.")
                        } else null
                    }.validationOnApply { component ->
                        if (component.text.isNullOrBlank()) {
                            error("Debug transport port is required.")
                        } else null
                    }
            }
            row("Absolute path to the WEB-INF directory of Sailpoint"){
                textField()
                    .bindText(::webInfPath)
                    .comment("Used to get all the sailpoints JAR and to create sailpoint.dtd")
                    .align(AlignX.FILL)
                    .validationOnInput { component ->
                        if (component.text.isNullOrBlank()) {
                            error("WEB-INF path is required.")
                        } else null
                    }.validationOnApply { component ->
                        if (component.text.isNullOrBlank()) {
                            error("WEB-INF path is required.")
                        }
                        else if(File(component.text).exists()){
                            error("The path to WEB-INF should exist")
                        }
                        else if(File(component.text + "/lib").exists()){
                            error("The directory WEB-INF should have the lib directory")
                        }
                        else null
                    }
            }
            row(""){
                checkBox("Create a sailpoint.std file")
                    .comment("If checked, the creating of the project might take much time.")
                    .bindSelected(::createStdFile)
            }
        }
    }

    private fun createReadmeFile(){
        val readme = File(projectPath.toString()).resolve("README.md")
        Files.writeString(readme.toPath(), "# $projectName\n\nGenerated by IIQDA-style wizard.\n")
    }



    private fun copyTemplates(){
        Files.copy(
            javaClass.getResourceAsStream("/templates/Workflow-Importer.xml"),
            projectPath.resolve("Workflow-Importer.xml") ,
            StandardCopyOption.REPLACE_EXISTING
        )
    }

    private fun createDefaultProperties(){
        val projectPreferences: Properties = Properties()

        projectPreferences.put(IIQPreferenceConstants.P_URL, iiqUrl)
        projectPreferences.put(IIQPreferenceConstants.P_USERNAME, username)
        projectPreferences.put(IIQPreferenceConstants.P_PASSWORD, password)
        projectPreferences.put("debugPort", debugPort)
        projectPreferences.put("debugTransport", debugTransportName)

        val stream = FileOutputStream("default.target.properties")
        projectPreferences.store(stream,"")
        stream.close()
        createReverseTargetProperties(projectPath, projectPreferences)
    }

    private fun createReverseTargetProperties(projectDir: Path, projectPreferences: Properties) {
        val filePath = projectDir.resolve("default.target.properties")

        // Crée ou écrase le fichier à chaque exécution
        Files.newBufferedWriter(
            filePath,
            Charsets.UTF_8,
            StandardOpenOption.CREATE,
            StandardOpenOption.TRUNCATE_EXISTING,
            StandardOpenOption.WRITE
        ).use { writer ->
            writer.write("# --- IdentityIQ reverse target properties ---")
            writer.newLine()

            projectPreferences.forEach { (key, value) ->
                writer.write("$key=$value")
                writer.newLine()
            }

            writer.newLine()
        }
    }

    private fun setDirectoryAsModule(project: Project){
        val moduleManager = ModuleManager.getInstance(project)
        val projectDir = File(project.basePath)
        val moduleFile = File(projectDir, "${projectName}.iml")

        ApplicationManager.getApplication().invokeLater {
            WriteCommandAction.runWriteCommandAction(project){
                val module = moduleManager.newModule(projectDir.toString(), "JAVA_MODULE")
                val localFS = LocalFileSystem.getInstance()
                val modifiableModel: ModifiableRootModel = ModuleRootManager.getInstance(module).modifiableModel
                val contentEntry = modifiableModel.addContentEntry(localFS.refreshAndFindFileByIoFile(projectDir)!!)
                val librairyTable = LibraryTablesRegistrar.getInstance().getLibraryTable(project)
                val library = librairyTable.createLibrary("IdentityIQ Library");
                val libraryModel = library.modifiableModel

                val srcFolder = File(projectDir, "src/main/java")
                val resFolder = File(projectDir, "src/main/resources")
                val srcVFile = localFS.refreshAndFindFileByIoFile(srcFolder)
                val resVFile = localFS.refreshAndFindFileByIoFile(resFolder)
                if (srcVFile != null)
                {
                    contentEntry.addSourceFolder(srcVFile, false)
                }

                if (resVFile != null)
                {
                    contentEntry.addSourceFolder(resVFile, false, "resources")
                }

                libraryModel.addJarDirectory("$webInfPath/lib", false)

                libraryModel.commit()

                val entry = modifiableModel.addLibraryEntry(library)
                entry.isExported = true

                modifiableModel.commit()

            }
        }
    }

    private fun createForlders(){
        foldersAndSubfoldersName.keys.forEach {
            val parentDir = Files.createDirectory(projectPath.resolve(it));
            foldersAndSubfoldersName.get(it)?.forEach {
                Files.createDirectory(parentDir.resolve(it));
            }
        }
    }

    private fun createDTDFile(project: Project){
        val pb = ProcessBuilder("cmd.exe", "/c", "$webInfPath/bin/iiq.bat console")
        pb.redirectErrorStream(true)
        val process = pb.start()

        val reader = BufferedReader(InputStreamReader(process.getInputStream()))
        val writer = BufferedWriter(OutputStreamWriter(process.getOutputStream()))

        // On lit la sortie en continu dans un thread séparé
        val output: BlockingQueue<String?> = LinkedBlockingQueue<String?>()
        val outputThread = Thread(Runnable {
            try {
                var line: String?
                while ((reader.readLine().also { line = it }) != null) {
                    println("[iiq] " + line)
                    output.add(line)
                }
            } catch (e: IOException) {
                e.printStackTrace()
            }
        })
        outputThread.setDaemon(true)
        outputThread.start()


        var ready = false
        val start = System.currentTimeMillis()
        val timeout: Long = 600000 // 2 minutes max

        while (System.currentTimeMillis() - start < timeout) {
            val line = output.poll(500, TimeUnit.MILLISECONDS)
            if (line == null) continue
            if (line.contains(">")) {
                ready = true
                break
            }
        }

        if (!ready) {
            System.err.println("⚠️ La console iiq n'a pas semblé prête dans le délai imparti.")
        } else {
            println("✅ Console prête, on exécute la commande dtd...")
            val projectDir = project.basePath
            writer.write("dtd $projectDir/sailpoint.dtd\r\n")
            writer.flush()
        }

    }
}