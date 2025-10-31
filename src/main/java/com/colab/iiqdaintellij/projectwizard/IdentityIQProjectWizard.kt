package com.colab.iiqdaintellij.projectwizard

import com.colab.iiqdaintellij.projectwizard.icon.IIQDAIcon
import com.colab.iiqdaintellij.projectwizard.step.IdentityIQProjectCustomWizardStep
import com.intellij.ide.wizard.NewProjectWizardStep
import com.intellij.ide.wizard.language.LanguageGeneratorNewProjectWizard
import com.intellij.openapi.util.IconLoader.getIcon
import org.jetbrains.annotations.Nls
import javax.swing.Icon

class IdentityIQProjectWizard: LanguageGeneratorNewProjectWizard {
    override val name: @Nls(capitalization = Nls.Capitalization.Title) String = "Identity IQ Project"
    override val icon: Icon = IIQDAIcon.IdentityIQ

    override fun createStep(parent: NewProjectWizardStep): NewProjectWizardStep {
        return IdentityIQProjectCustomWizardStep(parent)
    }
}