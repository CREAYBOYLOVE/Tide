// Adapted from iamshen/Lift, Practice.kt (MIT). See LICENSE-Lift.txt.
package app.tide

import kotlin.math.cos

data class Plan(val squeeze:Int, val hold:Int, val release:Int, val rest:Int, val reps:Int, val groups:Int) {
    val cycle = squeeze + hold + release + rest
    val goal = reps * groups
    fun values() = listOf(squeeze,hold,release,rest,reps,groups)
    fun encode() = values().joinToString(",")
    companion object {
        fun parse(data:String?):Plan? {
            val n = data?.split(",")?.map { it.toIntOrNull() ?: return null } ?: return null
            if(n.size != 6 || n[0] !in 1..60 || n[1] !in 0..60 || n[2] !in 1..60 ||
                n[3] !in 0..600 || n[4] !in 1..200 || n[5] !in 1..24) return null
            return Plan(n[0],n[1],n[2],n[3],n[4],n[5])
        }
    }
}
val defaultPlan = Plan(squeeze=1,hold=3,release=1,rest=5,reps=8,groups=3)
val demo = defaultPlan.copy(reps=2,groups=1)
val labels = listOf("准备","收紧","保持","放松","休息")
data class Phase(val id:Int, val left:Int, val progress:Float, val lift:Float)
fun liftProgress(position:Float) = ((1 - cos(Math.PI * position)) / 2).toFloat()

// A negative offset is the preparation period. Completion follows full relaxation.
fun Plan.phase(ms:Long):Phase? {
    if(ms < 0) return Phase(0, ((999-ms)/1000).toInt(),1+ms/3000f,0f)
    val step = ms/1000f
    val top = squeeze+hold
    val end = top+release
    val id = when {
        step < squeeze -> 1
        step < top -> 2
        step < end -> 3
        step < cycle -> 4
        else -> return null
    }
    val start = when(id) { 1->0; 2->squeeze; 3->top; else->end }
    val length = when(id) { 1->squeeze; 2->hold; 3->release; else->rest }
    val p = (step-start)/length
    val lift = when(id){1->liftProgress(p); 2->1f; 3->liftProgress(1f-p); else->0f}
    return Phase(id,start+length-ms.toInt()/1000,p,lift)
}
fun clock(seconds:Int) = "%02d:%02d".format(java.util.Locale.ROOT, seconds/60, seconds%60)
data class Day(val plan:Plan, val count:Int=0, val breaks:Int=0, val resumeRelax:Boolean=false, val active:Boolean=false, val interrupted:Boolean=false) {
    val hasProgress get() = count>0
    fun withPlan(next:Plan) = if(hasProgress || next==plan) this else Day(next,breaks=breaks)
    val done get() = count>=plan.goal
    val inGroup get() = count%plan.reps
    val group get() = count/plan.reps
    fun pause() = if(active) copy(active=false,breaks=breaks+1,interrupted=true) else this
    fun finishRep():Day {
        if(done || !active) return this
        return copy(count=count+1,resumeRelax=false,active=(count+1)%plan.reps!=0,interrupted=false)
    }
    fun encode() = listOf(plan.encode(),count,breaks,resumeRelax,active,interrupted).joinToString("|")
    companion object {
        fun parse(data:String?):Day? {
            val a = data?.split("|") ?: return null
            return Day(Plan.parse(a[0]) ?: return null,a[1].toInt(),a[2].toInt(),a[3].toBoolean(),a[4].toBoolean(),a[5].toBoolean())
        }
    }
}
