package app.tide
import org.junit.Test
import org.junit.Assert.*
class PracticeTest {
    @Test fun boundaries() {
        val times = listOf(-3000L,-1,0,999,1000,3999,4000,4999,5000,9999,10000)
        assertEquals(listOf(0,0,1,1,2,2,3,3,4,4,null),times.map { demo.phase(it)?.id })
        assertEquals(listOf(3,1,1,1,3,1,1,1,5,1,null),times.map { demo.phase(it)?.left })
    }
    @Test fun motion() {
        assertEquals(0f,demo.phase(0)!!.lift)
        assertEquals(1f,demo.phase(2000)!!.lift)
        assertEquals(0f,demo.phase(6000)!!.lift)
        assertTrue(demo.phase(4510)!!.lift < demo.phase(4500)!!.lift)
    }
    @Test fun skipEmpty() {
        val p = Plan(1,0,1,0,2,2)
        assertEquals(3,p.phase(1000)!!.id)
        assertNull(p.phase(2000))
    }
    @Test fun pauseAndRecover() {
        val d = Day(demo,active=true).finishRep().copy(resumeRelax=true)
        val recovered = Day.parse(d.encode())!!.pause().pause()
        assertEquals(Day(demo,1,1,true,interrupted=true),recovered)
        assertEquals(recovered,recovered.finishRep())
        assertTrue(recovered.copy(active=true).finishRep().done)
    }
    @Test fun separateGroups() {
        val d=Day(demo.copy(groups=2),1,active=true).finishRep()
        assertFalse(d.active); assertFalse(d.done); assertEquals(1,d.group)
        val end=d.copy(active=true).finishRep().finishRep()
        assertTrue(end.done); assertEquals(end,end.finishRep())
    }
    @Test fun pauseAtGroupStart() {
        val d=Day(demo.copy(groups=2),2,active=true).pause()
        assertTrue(Day.parse(d.encode())!!.interrupted)
        assertEquals(0,d.inGroup)
    }
    @Test fun validate() {
        assertNull(Plan.parse("1,2,0,0,10,2")); assertNull(Plan.parse(",,,,,"))
        assertEquals(demo,Plan.parse(demo.encode()))
        assertEquals("00:20",clock(demo.goal*demo.cycle))
    }
    @Test fun defaultSchedule() {
        assertEquals(listOf(1,3,1,5,8,3),defaultPlan.values())
        assertEquals(24,defaultPlan.goal)
        assertEquals("01:20",clock(defaultPlan.cycle*defaultPlan.reps))
        assertEquals("04:00",clock(defaultPlan.cycle*defaultPlan.goal))
        var d=Day(defaultPlan)
        repeat(3) { group ->
            d=d.copy(active=true)
            repeat(8){ d=d.finishRep() }
            assertFalse(d.active)
            assertEquals(group==2,d.done)
        }
    }
    @Test fun preservePriorVersion() {
        val old="2,1,3,2,6,2|4|1|true|false|true"
        assertEquals(old,Day.parse(old)!!.encode())
        assertEquals(Plan(2,1,3,2,6,2),Plan.parse("2,1,3,2,6,2"))
    }
    @Test fun switchFromTrialKeepsBreaks() {
        val trial=Day(Plan(5,0,5,0,5,5),breaks=1,interrupted=true)
        assertEquals(Day(defaultPlan,breaks=1),trial.withPlan(defaultPlan))
        val partial=trial.copy(count=1)
        assertEquals(partial,partial.withPlan(defaultPlan))
        val relaxing=trial.copy(resumeRelax=true)
        assertFalse(relaxing.hasProgress)
        assertEquals(Day(defaultPlan,breaks=1),relaxing.withPlan(defaultPlan))
    }
    @Test fun migrationWhenOnlyTrialWasInterruptedDuringRelease() {
        val sample=Day.parse("5,0,5,0,5,5|0|1|true|false|true")!!
        assertFalse(listOf(sample).any { it.hasProgress })
        assertEquals("1,3,1,5,8,3|0|1|false|false|false",sample.withPlan(defaultPlan).encode())
        assertTrue(listOf(sample,sample.copy(count=1)).any { it.hasProgress })
    }
}
