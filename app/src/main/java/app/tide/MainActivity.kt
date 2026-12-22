package app.tide

import android.Manifest
import android.app.*
import android.content.*
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.text.InputType
import android.view.*
import android.widget.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity:Activity() {
    private val db by lazy { storage() }
    private lateinit var root:FrameLayout
    private lateinit var cues:Cues
    private val bg=color("070D20")
    private var screen="home"
    private var date=LocalDate.now()
    private var dayState:Day?=null
    private var running=false
    private var preview=false
    private var pendingTime=-1
    private var origin=0L
    private var lastFrame=0L
    private var lastId=-1
    private var offset=0L
    private lateinit var flower:Bloom
    private lateinit var caption:TextView
    private lateinit var stats:TextView
    private lateinit var action:TextView
    private val match=-1
    private val wrap=-2
    private fun dp(n:Int)=(resources.displayMetrics.density*n+.5f).toInt()
    private fun box(bg:Int=0x28215BD4,r:Int=22,border:Int=0x46598EFF)=GradientDrawable().apply {
        setColor(bg);cornerRadius=dp(r).toFloat();setStroke(dp(1),border)
    }
    private fun col()=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    private fun row()=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL }
    private fun LinearLayout.put(v:View,h:Int=wrap,w:Int=match,weight:Float=0f,top:Int=0,side:Int=0) {
        addView(v,LinearLayout.LayoutParams(if(w>0)dp(w) else w,if(h>0)dp(h) else h,weight).apply {
            setMargins(dp(side),dp(top),dp(side),0)
        })
    }
    private fun txt(s:String,size:Int=15,tint:Int=white,bold:Boolean=false,center:Boolean=false)=TextView(this).apply {
        text=s;textSize=size.toFloat();setTextColor(tint);includeFontPadding=false
        gravity=if(center) Gravity.CENTER else Gravity.CENTER_VERTICAL
        if(bold) typeface=Typeface.DEFAULT_BOLD
        setLineSpacing(0f,1.1f)
    }
    private fun icon(id:Int,name:String,tint:Int=white,tap:(()->Unit)?=null)=ImageView(this).apply {
        setImageResource(id);setColorFilter(tint);contentDescription=name
        if(tap!=null) { background=box(0x362960DA,24,0x465C95FF); val pad=dp(11);setPadding(pad,pad,pad,pad);setOnClickListener{tap()} }
    }
    private fun primary(s:String,id:Int=0,click:()->Unit)=txt(s,18,white,true,true).apply {
        background=GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,intArrayOf(color("E8203B"),color("BA103B"))).apply {cornerRadius=dp(32).toFloat()}
        buttonIcon(this,id);setOnClickListener{click()}
    }
    private fun buttonIcon(v:TextView,id:Int) {
        val d=if(id==0) null else getDrawable(id)!!.mutate().apply{setTint(white);setBounds(0,0,dp(18),dp(18))}
        if(d!=null) {
            val b=android.text.SpannableString("    "+v.text)
            b.setSpan(android.text.style.ImageSpan(d,android.text.style.ImageSpan.ALIGN_BASELINE),0,1,0)
            v.text=b
        }
    }
    private fun link(s:String,click:()->Unit)=txt(s,15,pale,false,true).apply {setOnClickListener{click()}}
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun render(name:String,content:LinearLayout,scroll:Boolean=false) {
        screen=name;root.removeAllViews()
        if(scroll) {
            content.setPadding(dp(22),dp(12),dp(22),dp(32))
            root.addView(ScrollView(this).apply{isVerticalScrollBarEnabled=false;addView(content)})
        } else root.addView(content)
    }
    private fun page(name:String,title:String):LinearLayout {
        val v=col()
        v.put(row().apply {
            put(icon(R.drawable.back,"返回"){home()},44,44)
            put(txt(title,22,white,true,true),48,0,1f)
            put(Space(this@MainActivity),44,44)
        })
        render(name,v,true)
        return v
    }
    private fun card()=col().apply{background=box(0xBF12244B.toInt(),22,0x52538EFF);setPadding(dp(18),dp(16),dp(18),dp(16))}
    private fun LinearLayout.section(s:String)=put(txt(s,15,blue,true),top=24)
    private fun LinearLayout.paragraph(s:String)=put(txt(s,15,pale).apply{setLineSpacing(dp(5).toFloat(),1f)},top=10)
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        if(Build.VERSION.SDK_INT>=30) window.setDecorFitsSystemWindows(false)
        root=FrameLayout(this).apply {
            background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(color("461027"),bg,color("0B2867")))
            if(Build.VERSION.SDK_INT>=30) setOnApplyWindowInsetsListener { v,ins ->
                val i=ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                v.setPadding(i.left,i.top,i.right,i.bottom);ins
            }
        }
        setContentView(root)
        cues=Cues(this)
        // Keep unused drafts available without treating a trial as an approved plan.
        if(db.contains("plan") && !db.contains("presetReviewed")){
            val practiced=db.all.any { (key,value) ->
                key.startsWith("d:") && Day.parse(value as? String)?.hasProgress==true
            }
            val edit=db.edit().putBoolean("presetReviewed",true)
            if(!practiced) edit.putString("draft",db.getString("plan",null)).remove("plan")
            edit.apply()
        }
        if(Build.VERSION.SDK_INT>=33) onBackInvokedDispatcher.registerOnBackInvokedCallback(0){back()}
        home()
    }
    private fun save() {
        val d=dayState ?: return
        if(!preview) db.edit().putString("d:$date",d.encode()).commit()
    }
    private fun home() {
        running=false;preview=false
        date=LocalDate.now()
        val stored=day()
        if(stored?.active==true) db.edit().putString("d:$date",stored.pause().encode()).apply()
        dayState=plan()?.let{stored?.pause() ?: Day(it)}
        val d=dayState
        val p=d?.plan ?: defaultPlan
        val v=col()
        v.put(row().apply{
            put(icon(R.drawable.mark,"",red),32,32)
            put(txt("  潮息",25,white,true),52,0,1f)
            put(icon(R.drawable.history,"训练记录"){history()},44,44)
            put(Space(this@MainActivity),1,12)
            put(icon(R.drawable.tune,"设置"){settings()},44,44)
        },top=10,side=23)
        v.put(txt(date.format(DateTimeFormatter.ofPattern("M 月 d 日     EEEE",Locale.CHINA)),14,pale,false,true).apply {letterSpacing=.08f},top=22)
        v.put(Bloom(this,true),0,match,1f)
        v.put(txt(when {
            d==null -> "每日 ${p.groups} 组   ·   每组 ${p.reps} 次"
            d.done -> "今日练习已完成"
            pausedDay(d) -> "上次练到第 ${d.group+1} 组 · 第 ${d.inGroup+1} 次"
            else -> "今天还剩 ${p.groups-d.group} 组"
        },21,white,true,true))
        v.put(txt(listOf(p.squeeze,p.hold,p.release,p.rest).mapIndexedNotNull{i,n->if(n==0)null else labels[i+1]+" "+n+"秒"}.joinToString("   "),14,pale,false,true),top=10)
        val summary=card()
        summary.put(row().apply {
            put(icon(R.drawable.plan,"",blue),26,26)
            put(col().apply {
                put(txt(if(d==null)"确认每日计划" else "今日进度    ${d.group} / ${p.groups} 组",17,white,true))
                put(txt(if(d==null)"参考值  ·  每天 ${p.goal*p.cycle/60} 分钟  ·  术后请遵医嘱" else "${d.count} / ${p.goal} 次   ·   ${clock(d.count*p.cycle)} / ${clock(p.goal*p.cycle)}",13,pale),top=6)
            },wrap,0,1f,side=12)
            put(icon(R.drawable.next,"修改计划",pale),22,22)
        })
        if(d!=null) summary.put(ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{
            max=d.plan.goal;progress=d.count;progressTintList=android.content.res.ColorStateList.valueOf(blue)
        },8,top=10)
        summary.setOnClickListener{editPlan()}
        v.put(summary,side=24,top=27)
        val button=when {d==null->"预览动画";d.done->"查看记录";pausedDay(d)->"继续练习";else->"开始练习"}
        v.put(primary(button,if(d?.done==true) R.drawable.history else R.drawable.play){
            if(LocalDate.now()!=date) home()
            else if(d?.done==true) history()
            else start(d==null)
        },60,top=18,side=24)
        v.put(link(if(d==null)"预览不计入记录   ·   练习须知  ›" else "练习须知  ›"){guide()},54,top=3)
        render("home",v)
    }
    private fun pausedDay(d:Day)=d.interrupted
    private fun guide() {
        val v=page("guide","练习须知")
        v.section("01   先确认可以开始")
        v.paragraph("痔疮术后的恢复速度因人而异。请先向手术医生确认伤口情况、开始时间、动作时长和每日次数。动画预览仅供观看，请勿据此跟练。")
        v.section("02   参考计划的由来")
        v.paragraph("英国 NHS 男性控便训练资料给出每次 8 下、每天 3 组、两次用力之间至少休息 5 秒。美国 NIDDK 的一般盆底练习建议起步时尝试保持 3 秒。")
        v.paragraph("本应用为收紧、放松各加 1 秒过渡，每次用力约 4 秒，完全放松后再休息 5 秒。共 24 次，每天 4 分钟，不含准备时间。年龄不能决定术后训练量，请按医嘱调整。")
        v.section("03   轻轻提起，充分放松")
        v.paragraph("获准后，选择舒适的坐姿或卧姿。像忍住排气一样轻轻向内上方提起，保持自然呼吸，不要憋气、夹臀或向下用力。光花展开时完全放松。各组可分开完成，不用补练。")
        v.section("04   不适就停")
        v.paragraph("疼痛加重或出现新的出血时，请停止并联系手术团队。大量或持续出血、剧痛等情况请及时急诊。")
        v.section("资料来源")
        listOf("NHS  ·  男性肛门括约肌训练" to "https://www.gloshospitals.nhs.uk/your-visit/patient-information-leaflets/anal-sphincter-exercises-for-men/",
            "NIDDK  ·  盆底肌练习" to "https://www.niddk.nih.gov/health-information/urologic-diseases/kegel-exercises",
            "沈阳市卫健委  ·  痔疮术后康复" to "https://wjw.shenyang.gov.cn/ztzl/xsxxjkdjt/202506/t20250616_4864512.html",
            "中华中医药学会  ·  痔术后锻炼" to "https://www.cacm.org.cn/spskl/item/?item_id=10009",
            "NHS  ·  肛门括约肌练习" to "https://www.nth.nhs.uk/resources/anal-sphincter-exercises/",
            "NHS  ·  痔疮术后护理" to "https://www.guysandstthomas.nhs.uk/health-information/piles-haemorrhoids/surgery").forEach{ (s,url)->
            v.put(txt("$s   ↗",14,pale).apply{setOnClickListener{
                try {startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)))} catch(_:ActivityNotFoundException){toast("未找到浏览器")}
            }},46)
        }
        v.put(primary("返回首页"){home()},54,top=16)
    }
    private fun editPlan() {
        val v=page("plan","每日计划")
        val existing=plan() ?: defaultPlan
        val fields=mutableListOf<EditText>()
        val current=day()?.let{it.hasProgress || (it.resumeRelax && plan()!=null)}==true
        v.paragraph(if(current)"今天已开始练习。修改将于明天生效，保留今天的进度。" else "以下为可调整的参考值。痔术后请先让手术医生确认能否开始以及合适的训练量。")
        val panel=card()
        val total=txt("填写后显示每日总时长",15,blue,true,true)
        val confirm=CheckBox(this).apply{
            text="我已向医生确认可以开始和以上训练量";setTextColor(white);textSize=14f
        }
        fun read()=Plan.parse(fields.joinToString(","){it.text.toString()})
        fun update(){
            confirm.isChecked=false
            val p=read()
            total.text=if(p==null) "填写后显示每日总时长" else "每天 ${p.goal} 次   ·   共 ${clock(p.cycle*p.goal)}   ·   每组 ${clock(p.cycle*p.reps)}"
        }
        val names=listOf("收紧","保持","放松","休息","每组次数","每日组数")
        names.forEachIndexed { i,name->
            val input=EditText(this).apply {
                textSize=17f;gravity=Gravity.CENTER;setTextColor(white);setHintTextColor(pale)
                background=box(0xA307102D.toInt(),12);inputType=InputType.TYPE_CLASS_NUMBER
                hint=listOf("1–60","0–60","1–60","0–600","1–200","1–24")[i]
                contentDescription=name;setSingleLine()
                setText(existing.values()[i].toString())
                setSelectAllOnFocus(true)
                addTextChangedListener(object:android.text.TextWatcher {
                    override fun beforeTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                    override fun onTextChanged(s:CharSequence?,a:Int,b:Int,c:Int){}
                    override fun afterTextChanged(s:android.text.Editable?){update()}
                })
            }
            fields.add(input)
            panel.put(row().apply {
                put(txt(name,16),46,0,1f)
                put(input,45,96)
                put(txt(if(i<4)" 秒" else if(i==4)" 次" else " 组",15,pale,false,true),46,36)
            },54)
        }
        update()
        v.put(panel,top=16)
        v.put(total,48)
        fun fillPlan(p:Plan) {
            fields.forEachIndexed { i,f -> f.setText(p.values()[i].toString()) }
        }
        val draft=Plan.parse(db.getString("draft",null))
        v.put(row().apply {
            put(link("填入参考计划"){fillPlan(defaultPlan)},44,0,1f)
            if(draft!=null) put(link("查看原试填值"){fillPlan(draft)},44,0,1f)
        })
        v.paragraph("收紧和保持都算用力时间。放松后保持松弛，休息时不要再收紧。各组分开完成，资料见练习须知。")
        v.put(confirm,58)
        v.put(primary(if(current)"保存明日计划" else "保存计划"){
            val p=read()
            if(p==null) toast("请检查各项数值是否完整、在范围内")
            else if(!confirm.isChecked) toast("请先与手术医生确认")
            else {
                val today=LocalDate.now()
                val edit=db.edit().putString("plan",p.encode()).putBoolean("presetReviewed",true)
                if(!current) day(today)?.let { edit.putString("d:$today",it.withPlan(p).encode()) }
                edit.apply()
                getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(root.windowToken,0)
                home()
            }
        },56,top=5)
    }
    private fun history(){
        val v=page("history","训练记录")
        val keys=db.all.keys.filter{it.startsWith("d:")}.sortedDescending()
        val days=keys.mapNotNull{key->Day.parse(db.getString(key,null))?.let{key.drop(2) to it.pause()}}
        v.section("累计完成")
        v.put(txt("${days.count{it.second.count>0}} 天    ·    ${days.sumOf{it.second.count}} 次    ·    ${clock(days.sumOf{it.second.count*it.second.plan.cycle})}",22,white,true),top=12)
        v.paragraph("时长按完整动作计算，包含放松和休息，不含准备、暂停和预览。")
        if(days.isEmpty()) v.put(txt("还没有训练记录",17,pale,false,true),160)
        for((dateStr,d) in days) {
            val p=d.plan
            v.put(card().apply{
                put(txt(dateStr+if(d.done)"     已完成" else "     ${d.group} / ${p.groups} 组",17,blue,true))
                put(txt("${d.count} 次    ·    ${clock(d.count*p.cycle)}    ·    中断 ${d.breaks} 次",15),top=11)
                put(txt("每组 ${p.reps} 次   ·   每次 ${p.cycle} 秒",13,pale),top=7)
            },top=14)
        }
    }
    private fun setTime(minutes:Int) {
        db.edit().putInt("time",minutes).apply();schedule(minutes)
        if(minutes<0) getSystemService(NotificationManager::class.java).cancel(1)
        settings()
    }
    private fun askReminder(){
        if(plan()==null) {toast("保存每日计划后即可设置提醒");editPlan();return}
        val time=db.getInt("time",-1).let{if(it<0) 1200 else it}
        TimePickerDialog(this,{_,h,m->
            pendingTime=h*60+m
            if(notificationsOn()) setTime(pendingTime)
            else if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=0)
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),17)
            else notificationHelp()
        },time/60,time%60,true).show()
    }
    private fun notificationHelp(){
        AlertDialog.Builder(this).setTitle("通知未开启").setMessage("请在系统设置中允许潮息发送通知，返回后重新选择时间。")
            .setPositiveButton("去设置"){_,_->startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName))}
            .setNegativeButton("取消",null).show()
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,result:IntArray) {
        super.onRequestPermissionsResult(code,permissions,result)
        if(code==17 && pendingTime>=0) {
            if(result.firstOrNull()==0 && notificationsOn()) setTime(pendingTime)
            else notificationHelp()
        }
    }
    private fun voicePicker():LinearLayout {
        val choices=listOf("甜美","轻柔").map { name ->
            txt(name,16,white,true,true).also {
                buttonIcon(it,R.drawable.play)
                it.contentDescription="选择并试听"+name+"女声"
            }
        }
        fun select(soft:Boolean) {
            choices.forEachIndexed { i,button ->
                val selected=soft==(i==1)
                button.isSelected=selected
                button.background=if(selected) box(color("2258CE"),16,color("639AFF")) else box(0x66061026,16)
            }
        }
        select(db.getBoolean("softVoice",false))
        return row().apply {
            choices.forEachIndexed { i,button ->
                button.setOnClickListener {
                    db.edit().putBoolean("softVoice",i==1).apply()
                    select(i==1)
                    cues.previewVoice()
                }
                put(button,46,0,1f,side=4)
            }
        }
    }
    private fun settings(){
        val v=page("settings","设置")
        v.section("训练引导")
        val sound=card()
        for((key,name) in listOf("voice" to "中文语音","sound" to "提示音","vibe" to "振动")){
            sound.put(Switch(this).apply {
                text=name; textSize=16f;setTextColor(white);isChecked=db.getBoolean(key,false)
                setOnCheckedChangeListener{_,b->db.edit().putBoolean(key,b).apply();if(b)cues.play(3) else cues.stop()}
            },50)
            if(key=="voice") {
                sound.put(voicePicker(),top=3)
                sound.put(txt("点击试听并切换，蓝色为当前女声",13,pale,false,true),36)
            }
        }
        v.put(sound,top=10)
        v.section("每日提醒")
        val time=db.getInt("time",-1)
        val label=when{time<0->"未开启";!notificationsOn()->"通知已禁用";else->clock(time)}
        v.put(card().apply {
            put(txt("提醒时间      $label     ›",17,white,true).apply{setOnClickListener{askReminder()}},45)
            if(time>=0) put(txt("关闭提醒",15,blue).apply{setOnClickListener{setTime(-1)}},43)
        },top=10)
        v.paragraph("只在当天未完成时提醒，通知不含训练内容。系统省电可能延迟提醒。")
        v.section("计划与说明")
        v.put(txt("设置每日计划    ›",16).apply{setOnClickListener{editPlan()}},49)
        v.put(txt("动画预览    ›",16).apply{setOnClickListener{start(true)}},49)
        v.put(txt("练习须知与资料来源    ›",16).apply{setOnClickListener{guide()}},49)
        v.paragraph("潮息  1.2.0    ·    离线使用，记录仅保存在本机。\n部分代码改编自 iamshen / Lift（MIT）。")
    }
    private fun start(isPreview:Boolean) {
        preview=isPreview
        if(preview) dayState=Day(demo)
        val d=dayState ?: return
        val v=col()
        v.put(txt(if(preview)"动画预览" else "第 ${d.group+1} / ${d.plan.groups} 组",21,white,true,true),52,top=14)
        stats=txt("",16,blue,false,true);v.put(stats,42)
        flower=Bloom(this,false);v.put(flower,0,match,1f)
        caption=txt("",19,white,true,true);v.put(caption,60,side=12)
        v.put(txt(if(preview)"仅供观看，请勿跟练 · 不计入记录" else "自然呼吸，感到不适请立即停止",14,pale,false,true),40)
        action=primary("暂停",R.drawable.pause){if(running) pauseRun(true) else resumeRun()}
        v.put(action,60,top=22,side=24)
        v.put(link(if(preview)"结束预览" else "保存并退出"){pauseRun(false);home()},62)
        render("practice",v)
        resumeRun()
    }
    private fun resumeRun(){
        if(!preview && date!=LocalDate.now()){home();return}
        dayState=dayState!!.copy(active=true,interrupted=false)
        save()
        val d=dayState!!
        offset=if(d.resumeRelax)(d.plan.squeeze+d.plan.hold)*1000L else 0L
        flower.paused=false
        action.text="暂停";buttonIcon(action,R.drawable.pause)
        running=true;lastId=-1
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        lastFrame=SystemClock.elapsedRealtime();origin=lastFrame+3000
        frame.run()
    }
    private fun halt(){
        running=false;flower.removeCallbacks(frame);cues.stop()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    private fun pauseRun(feedback:Boolean){
        if(!running)return
        halt()
        dayState=dayState!!.pause();save()
        action.text="继续";buttonIcon(action,R.drawable.play)
        flower.paused=true;flower.phase=null;flower.contentDescription="已暂停";flower.invalidate()
        caption.text=if(preview)"预览已暂停" else "先放松，进度已保存"
        if(feedback)cues.play(6)
    }
    private val frame=object:Runnable {
        override fun run(){
            if(!running)return
            val now=SystemClock.elapsedRealtime()
            if(now-lastFrame>1100){pauseRun(true);return}
            lastFrame=now
            var d=dayState!!
            val p=d.plan
            var ms=now-origin
            val prep=ms<0
            if(!prep) ms+=offset
            if(ms>=p.cycle*1000L) {
                d=d.finishRep();dayState=d;save()
                if(!d.active){finishGroup(d);return}
                ms-=p.cycle*1000L
                origin=now-ms;offset=0
            }
            val phase=p.phase(ms)!!
            if(lastId!=phase.id || flower.phase?.left!=phase.left) {
                if(!preview && LocalDate.now()!=date){pauseRun(true);home();toast("新的一天已开始，请重新确认计划");return}
                if(phase.id!=lastId){
                    if(phase.id==3 && !d.resumeRelax){
                        dayState=d.copy(resumeRelax=true);save()
                    }
                    lastId=phase.id
                    cues.play(lastId)
                    caption.text=if(preview)listOf("即将演示","光花向内合拢","保持收拢","光花向外舒展","完全放松")[lastId]
                        else listOf("放松，准备开始","轻轻向内提起","自然呼吸，不憋气","慢慢松开","保持放松")[lastId]
                }
                val remaining=(p.reps-d.inGroup)*p.cycle-(if(prep)offset else ms).toInt()/1000
                stats.text="第 ${d.inGroup+1} / ${p.reps} 次     ·     本组剩余 ${clock(remaining)}"
                flower.contentDescription=labels[lastId]+" "+phase.left+" 秒"
            }
            flower.phase=phase;flower.invalidate()
            flower.postOnAnimationDelayed(this,12)
        }
    }
    private fun finishGroup(d:Day){
        halt();cues.play(5)
        if(!preview && d.done)getSystemService(NotificationManager::class.java).cancel(1)
        val v=col()
        v.put(Bloom(this,true),0,match,1f)
        v.put(txt(when{preview->"预览结束";d.done->"今日练习已完成";else->"第 ${d.group} 组已完成"},24,white,true,true))
        v.put(txt(if(preview)"预览未计入训练记录" else "今日完成 ${d.count} 次   ·   ${clock(d.count*d.plan.cycle)}",16,pale,false,true),56)
        v.put(primary("返回首页"){home()},60,top=28,side=24)
        v.put(Space(this),70);render("end",v)
    }
    private fun back(){
        when(screen){
            "home"->moveTaskToBack(true)
            "practice"->if(running)pauseRun(true) else home()
            else->home()
        }
    }
    @Deprecated("For Android 8–12")
    override fun onBackPressed()=back()
    override fun onPause(){
        pauseRun(false);cues.stop()
        super.onPause()
    }
    override fun onResume(){
        super.onResume()
        if(date!=LocalDate.now() && screen!="plan")home()
        else if(screen=="settings")settings()
    }
    override fun onDestroy(){cues.release();super.onDestroy()}
}

