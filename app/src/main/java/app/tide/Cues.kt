package app.tide

import android.content.Context
import android.media.*
import android.os.*

class Cues(private val ctx:Context) {
    private val prefs=ctx.storage()
    private val motor=ctx.getSystemService(Vibrator::class.java)
    private val pool=SoundPool.Builder().setMaxStreams(3).setAudioAttributes(AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()).build()
    private fun load(vararg ids:Int)=ids.map{ pool.load(ctx,it,1) }
    private val sweet=load(R.raw.ready,R.raw.lift,R.raw.hold,R.raw.release,R.raw.rest,R.raw.done,R.raw.pause)
    private val soft=load(R.raw.soft_ready,R.raw.soft_lift,R.raw.soft_hold,R.raw.soft_release,R.raw.soft_rest,R.raw.soft_done,R.raw.soft_pause)
    private val chimes=load(R.raw.up,R.raw.down)
    private var stream=0
    private var bell=0
    fun stop(){ pool.stop(stream);pool.stop(bell);motor.cancel() }
    private fun speak(id:Int){
        val voice=if(prefs.getBoolean("softVoice",false)) soft else sweet
        stream=pool.play(voice[id],1f,1f,1,0,1f)
    }
    fun previewVoice(){ stop();speak(4) }
    fun play(id:Int){
        stop()
        if(prefs.getBoolean("voice",false)) speak(id)
        if(prefs.getBoolean("sound",false)) bell=pool.play(chimes[if(id==1 || id==5) 0 else 1],.62f,.62f,1,0,1f)
        if(prefs.getBoolean("vibe",false)) motor.vibrate(VibrationEffect.createOneShot(if(id==3) 85L else 38L,VibrationEffect.DEFAULT_AMPLITUDE))
    }
    fun release(){stop();pool.release()}
}
