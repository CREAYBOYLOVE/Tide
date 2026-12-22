package app.tide

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.View
import kotlin.math.*

fun color(hex:String) = Color.parseColor("#"+hex)
val blue = color("82BAFF")
val red = color("FF405A")
val white = color("F9FBFF")
val pale = color("B5C7ED")

// All geometry is in a 400-unit square. The petal envelope follows the timer, never a second clock.
class Bloom(context:Context, val idle:Boolean):View(context) {
    var phase:Phase?=null
    var paused=false
    private val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap=Paint.Cap.ROUND; textAlign=Paint.Align.CENTER }
    private val film=Path()
    private val halo=RadialGradient(0f,0f,199f,intArrayOf(color("993D469D"),color("841736A4"),color("002048B2")), floatArrayOf(0f,.48f,1f),Shader.TileMode.CLAMP)
    private val cool=SweepGradient(0f,0f,intArrayOf(blue,color("124FE7"),color("90D8FF"),color("1261FF"),color("36A1FF"),blue),null)
    private val warm=SweepGradient(0f,0f,intArrayOf(red,color("A30931"),color("FF4252"),color("FF798A"),color("F3082C"),red),null)
    private val rim=RadialGradient(0f,0f,128f,intArrayOf(color("00142E59"),color("004174E9"),color("7A305BE3"),color("007CD7FC")),floatArrayOf(0f,.45f,.77f,1f),Shader.TileMode.CLAMP)
    private val core=RadialGradient(-18f,-22f,105f,intArrayOf(color("F21B3372"),color("FB070F28"),color("DC163A84")),floatArrayOf(0f,.62f,1f),Shader.TileMode.CLAMP)
    private val lotus=context.getDrawable(R.drawable.mark)!!.mutate().apply { setBounds(-116,-116,116,116); setTint(white) }
    private val dots=kotlin.random.Random(34).let{r->List(78){ floatArrayOf(r.nextFloat()*6.28f,94f+115*r.nextFloat(),.38f+1.14f*r.nextFloat()) }}
    private val thin=Typeface.create("sans-serif-light",Typeface.NORMAL)
    private val moving=ValueAnimator.areAnimatorsEnabled()
    private fun stroke(w:Float,c:Int) { brush.shader=null;brush.color=c;brush.style=Paint.Style.STROKE;brush.strokeWidth=w }
    private fun fill(c:Int) { brush.shader=null;brush.color=c;brush.style=Paint.Style.FILL }
    private fun Canvas.spark(x:Float,y:Float,size:Float) {
        save();translate(x,y);scale(size,size)
        film.rewind();film.moveTo(0f,-1.2f)
        film.quadTo(.1f,-.12f,.86f,0f);film.quadTo(.1f,.12f,0f,1.2f)
        film.quadTo(-.1f,.12f,-.86f,0f);film.quadTo(-.1f,-.12f,0f,-1.2f)
        drawPath(film,brush);restore()
    }
    // Pre-render only the fine ribbon strokes. Each petal still moves independently.
    private val layerPaint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val bounds=RectF(-110f,-160f,110f,80f)
    private fun petal(outer:Boolean):Bitmap {
        val bitmap=Bitmap.createBitmap(660,720,Bitmap.Config.ARGB_8888)
        val c=Canvas(bitmap)
        c.scale(3f,3f);c.translate(110f,160f)
        val silk=if(outer) cool else warm
        val tip=if(outer)151f else 130f
        for(j in 0..8) {
            val q=j/8f
            film.rewind();film.moveTo(-52f,32f)
            film.cubicTo(-111f+q*46,-39f,-74f,-tip,0f,-tip+q*22)
            film.cubicTo(75f,-tip+q*29,100f,-31f,22f,57f)
            film.cubicTo(-2f,76f,-38f,65f,-52f,32f)
            if(j==0){
                fill(white);brush.shader=silk;brush.alpha=if(outer) 68 else 61
                c.drawPath(film,brush)
            }
            stroke(if(j==0) 1.5f else .65f,white)
            brush.shader=silk;brush.alpha=if(j==0) 245 else 109-j*9
            c.drawPath(film,brush)
        }
        return bitmap
    }
    private val outerLayer=petal(true)
    private val innerLayer=petal(false)
    private val threads=Path().apply {
        for(i in 0..15) {
            val a=i*PI/8
            fun point(r:Float,angle:Double) = PointF(r*cos(angle).toFloat(),r*sin(angle).toFloat())
            val start=point(70f,a)
            val tip=point(169f,a)
            moveTo(start.x,start.y);lineTo(tip.x,tip.y)
            for(r in listOf(101f,130f,159f)) {
                val left=point(r,a)
                val mid=point(r-13,a+PI/16)
                val right=point(r,a+PI/8)
                moveTo(left.x,left.y);quadTo(mid.x,mid.y,right.x,right.y)
            }
        }
    }
    private val epoch=SystemClock.uptimeMillis()
    override fun onDraw(c:Canvas) {
        val t=if(moving && !paused) (SystemClock.uptimeMillis()-epoch)/1000f else 0f
        val p=phase
        val amount=when {
            idle -> .055f*(1-cos(t*1.35f))
            p?.id==4 -> 0f
            else -> p?.lift ?: 0f
        }
        val size=min(width,height)/400f
        c.save();c.translate(width/2f,height/2f);c.scale(size,size)
        fill(white);brush.shader=halo;c.drawCircle(0f,0f,199f,brush)
        for((i,d) in dots.withIndex()) {
            val a=d[0]+.027f*t
            val radius=d[1]*(1-.17f*amount)+4f*sin(t+i)
            val x=cos(a)*radius;val y=sin(a)*radius
            fill(when(i%3){0->red;1->blue;else->white});brush.alpha=(140+100*sin(1.25f*t+i)).toInt()
            if(i%17==0) c.spark(x,y,3.6f+1.4f*sin(t+i)) else c.drawCircle(x,y,d[2],brush)
        }
        val accent=if(p?.id==1 || p?.id==2) red else blue
        stroke(.85f,0x443F86FF)
        c.drawPath(threads,brush)
        stroke(.7f,0x5B5087FF);c.drawCircle(0f,0f,169f,brush)
        for(i in 0..59) {
            stroke(if(i%5==0) 1.6f else .9f,if(i%5==0) 0xC0EEF3FF.toInt() else 0x806AA1FC.toInt())
            c.drawLine(0f,-169f,0f,if(i%5==0) -164f else -167f,brush);c.rotate(6f)
        }
        val arc=if(idle) t*8f else 360f*(p?.progress?:0f)
        if(!idle) {
            stroke(3.3f,accent)
            c.drawArc(-169f,-169f,169f,169f,-90f,arc,false,brush)
        }
        c.save();c.rotate(arc);fill(accent);brush.alpha=90;c.drawCircle(0f,-169f,8f,brush)
        fill(white);c.drawCircle(0f,-169f,3.6f,brush);c.restore()

        c.save()
        val scale=if(moving) 1-.32f*amount else 1f
        c.scale(scale,scale);c.rotate(5*t)
        fill(white);brush.shader=rim;c.drawCircle(0f,0f,128f,brush)
        // Two interleaved translucent flower layers, each built from curved ribbons.
        for(i in 0..15) {
            val outer=i<8
            val angle=45f*(i%8)+(if(outer) 0f else 22.5f-9*t)
            val sway=sin(t*.86f+i*.67f)
            c.save();c.rotate(angle)
            c.skew(.07f*sway,0f)
            c.scale(1+.035f*sway,1+.04f*sin(t*1.4f+i*.86f))
            layerPaint.alpha=if(outer) 255 else (170+85*amount).toInt()
            c.drawBitmap(if(outer) outerLayer else innerLayer,null,bounds,layerPaint)
            c.restore()
        }
        c.restore()
        val center=76f-12*amount
        fill(white);brush.shader=core;c.drawCircle(0f,0f,center,brush)
        stroke(1.4f,accent);c.drawCircle(0f,0f,center,brush)
        stroke(.7f,0x77A2BEFF);c.drawCircle(0f,0f,center+6,brush)
        fill(white)
        if(idle) {
            c.save();c.scale(.25f,.25f);lotus.draw(c);c.restore()
            c.spark(0f,-42f,4.5f)
        } else if(paused) {
            brush.textSize=22f;c.drawText("已暂停",0f,8f,brush)
        } else if(p!=null) {
            brush.textSize=20f;c.drawText(labels[p.id],0f,-15f,brush)
            brush.typeface=thin;brush.textSize=if(p.left>99) 42f else 53f
            c.drawText(p.left.toString(),0f,39f,brush);brush.typeface=null
        }
        c.restore()
        if(idle && moving && isShown) postInvalidateDelayed(32)
    }
}
