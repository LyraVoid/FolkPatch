package me.bmax.apatch.ui.screen.module

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Collator
import java.util.Locale

class ModuleSortTest {
    private val collator = Collator.getInstance(Locale.ENGLISH)

    @Test
    fun priorityGroupsComeBeforeAlphabeticalModules() {
        val modules = listOf(
            fact("alpha"),
            fact("zygisknext"),
            fact("meta", meta = true),
        )

        val sorted = modules.sortedWith(
            moduleSortComparator(collator, ModuleSortPriorityGroups.toSet(), enabledFirst = false)
        )

        assertEquals(listOf("meta", "zygisknext", "alpha"), sorted.map { it.id })
    }

    @Test
    fun zygiskProviderPrecedesZygiskConsumers() {
        val modules = listOf(
            fact("foozygisk"),
            fact("zygisknext"),
        )

        val sorted = modules.sortedWith(
            moduleSortComparator(
                collator,
                setOf(ModuleSortGroup.Zygisk),
                enabledFirst = false,
            )
        )

        assertEquals(listOf("zygisknext", "foozygisk"), sorted.map { it.id })
    }

    @Test
    fun enabledFirstStaysInsideTheSameGroup() {
        val modules = listOf(
            fact("alpha", enabled = false),
            fact("meta-off", meta = true, enabled = false),
            fact("meta-on", meta = true),
        )

        val sorted = modules.sortedWith(
            moduleSortComparator(
                collator,
                setOf(ModuleSortGroup.MetaModule),
                enabledFirst = true,
            )
        )

        assertEquals(listOf("meta-on", "meta-off", "alpha"), sorted.map { it.id })
    }

    @Test
    fun customOrderKeepsUnknownModulesAtTheEnd() {
        val modules = listOf(
            fact("new"),
            fact("second"),
            fact("first"),
        )

        val sorted = modules.sortedWith(
            customModuleOrderComparator(collator, listOf("first", "second"))
        )

        assertEquals(listOf("first", "second", "new"), sorted.map { it.id })
        assertTrue(reconcileModuleCustomOrder(listOf("first"), listOf("first", "new")) == listOf("first", "new"))
    }

    @Test
    fun nameDirectionUsesModuleNamesAndKeepsGroupPriority() {
        val modules = listOf(fact("a", name = "Zulu"), fact("z", name = "Alpha"), fact("meta", meta = true))
        val priorities = setOf(ModuleSortGroup.MetaModule)

        fun sortedIds(order: ModuleNameOrder) = modules.sortedWith(
            moduleSortComparator(collator, priorities, enabledFirst = false, nameOrder = order)
        ).map { it.id }

        assertEquals(listOf("meta", "a", "z"), sortedIds(ModuleNameOrder.Default))
        assertEquals(listOf("meta", "z", "a"), sortedIds(ModuleNameOrder.Ascending))
        assertEquals(listOf("meta", "a", "z"), sortedIds(ModuleNameOrder.Descending))
    }

    @Test
    fun inlineEditingTemporarilyOverridesPriorityAndNameOrder() {
        val modules = listOf(fact("b", name = "Same"), fact("a", name = "Same"), fact("meta", meta = true))
        val customOrder = listOf("b", "a", "meta")

        fun sortedIds(editing: Boolean) = modules.sortedWith(
            moduleSortComparator(
                collator, setOf(ModuleSortGroup.MetaModule), enabledFirst = false,
                nameOrder = ModuleNameOrder.Ascending, customOrder = customOrder, editing = editing,
            )
        ).map { it.id }

        assertEquals(customOrder, sortedIds(editing = true))
        assertEquals(listOf("meta", "b", "a"), sortedIds(editing = false))
    }

    private fun fact(
        id: String,
        meta: Boolean = false,
        enabled: Boolean = true,
        name: String = id,
    ) = ModuleSortFacts(
        id = id,
        name = name,
        metaModule = meta,
        hasWebUi = false,
        hasActionScript = false,
        enabled = enabled,
    )
}
