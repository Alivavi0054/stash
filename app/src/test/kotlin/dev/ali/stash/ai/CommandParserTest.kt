package dev.ali.stash.ai

import dev.ali.stash.budget.PlanStyle
import dev.ali.stash.money.AmountInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandParserTest {
    private val names = listOf("Food", "Games", "Transport", "Other")
    private fun p(text: String) = CommandParser.parseRules(text, names)

    @Test fun addCategory() {
        assertEquals(Command.AddCategory("Gym", 2000), p("add a category for gym, $20"))
        assertEquals(Command.AddCategory("Coffee", null), p("add catogory coffee"))
        assertEquals(Command.AddCategory("School supplies", 1500), p("create a new category called school supplies 15"))
    }

    @Test fun removeCategory() {
        assertEquals(Command.RemoveCategory("Transport"), p("remove transportation"))
        assertEquals(Command.RemoveCategory("Transport"), p("i dont need transportation cause we cant use uber"))
        assertEquals(Command.RemoveCategory("Games"), p("delete the games category"))
    }

    @Test fun setLimit() {
        assertEquals(Command.SetLimit("Food", 10000), p("make food 100"))
        assertEquals(Command.SetLimit("Games", 1500), p("set games to $15"))
    }

    @Test fun plans() {
        assertEquals(Command.Plan(PlanStyle.SAVING), p("edit the catogrys for the best most saving"))
        assertEquals(Command.Plan(PlanStyle.COMFORTABLE), p("adjust the money for each catogoy for my most confortable"))
    }

    @Test fun affordStillWorks() {
        assertEquals(Command.Afford(AmountInput(1000, "burger")), p("10 burger"))
        assertEquals(Command.Afford(AmountInput(4000, "what if I buy headphones")), p("what if I buy headphones 40"))
    }

    @Test fun unknown() {
        assertNull(p("hello there"))
        assertNull(p("remove pizza")) // no such category
    }

    @Test fun aiJsonIsValidatedAgainstUserText() {
        assertEquals(Command.AddCategory("Gym", 2000), CommandParser.fromAiJson("""{"action":"add","name":"gym","amount":20}""", "i want to track gym stuff, 20 bucks", names))
        assertEquals(Command.AddCategory("Gym", null), CommandParser.fromAiJson("""{"action":"add","name":"gym","amount":50}""", "track gym", names)) // invented amount dropped
        assertEquals(Command.RemoveCategory("Games"), CommandParser.fromAiJson("""{"action":"remove","name":"games"}""", "no more gaming", names))
        assertNull(CommandParser.fromAiJson("""{"action":"remove","name":"pizza"}""", "x", names))
        assertEquals(Command.Plan(PlanStyle.SAVING), CommandParser.fromAiJson("""```json {"action":"plan","style":"saving"} ```""", "help me save", names))
        assertNull(CommandParser.fromAiJson("sure! I'll do that", "x", names))
    }

    @Test fun categoryMatchingIsForgiving() {
        assertEquals("Transport", CommandParser.matchCategory("transportation", names))
        assertEquals("Games", CommandParser.matchCategory("gaming", names))
        assertEquals("Food", CommandParser.matchCategory("FOOD", names))
        assertNull(CommandParser.matchCategory("fo", names))
    }

    @Test fun moveBetweenCategories() {
        val withSuper = names + "Supermarket"
        assertEquals(
            Command.MoveLimit("Food", "Supermarket", null),
            CommandParser.parseRules("then decrease my thing in food and increase my thing in supermarket, because I buy more supermarket food than buy stuff outside", withSuper),
        )
        assertEquals(Command.MoveLimit("Food", "Games", 2000), p("move $20 from food to games"))
        assertEquals(Command.MoveLimit("Games", "Food", 1000), p("lower games and raise food by 10"))
        assertEquals(Command.MoveLimit("Food", "Games", null), CommandParser.fromAiJson("""{"action":"move","from":"food","to":"gaming","amount":null}""", "shift some food money to games", names))
    }

    @Test fun raiseOrLowerOneCategory() {
        val withSuper = names + "Supermarket"
        assertEquals(
            Command.AdjustLimit("Supermarket", up = true, amountCents = null),
            CommandParser.parseRules("does oreos from the supermarket count as food? the supermarket is lower so make supermarket higher", withSuper),
        )
        assertEquals(Command.AdjustLimit("Food", up = false, amountCents = 1000), p("lower food by 10"))
        assertEquals(Command.AdjustLimit("Games", up = true, amountCents = null), p("increase games"))
        assertEquals(Command.Afford(AmountInput(1000, "can I buy more food for")), p("can I buy more food for 10"))
        assertEquals(Command.AdjustLimit("Food", up = true, amountCents = 500), CommandParser.fromAiJson("""{"action":"adjust","name":"food","direction":"up","amount":5}""", "bump food 5", names))
    }

    @Test fun teachWhereThingsGo() {
        val withSuper = names + "Supermarket"
        assertEquals(Command.Teach("oreos", "Supermarket"), CommandParser.parseRules("oreos count as supermarket", withSuper))
        assertEquals(Command.Teach("mcdonalds", "Food"), CommandParser.parseRules("McDonalds is food", withSuper))
        assertEquals(Command.Teach("target", "Supermarket"), CommandParser.parseRules("target goes in supermarket", withSuper))
        assertNull(CommandParser.parseRules("does oreos count as food?", withSuper))
    }

    @Test fun fitBudget() {
        assertEquals(Command.Plan(PlanStyle.FIT), p("fit my limits to my money"))
        assertEquals(Command.Plan(PlanStyle.FIT), p("fix my budget"))
    }
}
