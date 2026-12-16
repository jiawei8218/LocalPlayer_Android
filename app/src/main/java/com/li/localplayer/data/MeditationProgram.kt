package com.li.localplayer.data

/** 冥想课程条目类型：知识阅读 / 引导练习。 */
enum class LessonKind { Reading, Practice }

/** 练习过程中的引导语，at 为进度比例（0..1）。 */
data class LessonCue(val at: Float, val text: String)

data class MeditationLesson(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: LessonKind,
    val minutes: Int,
    val intro: String = "",
    val paragraphs: List<String> = emptyList(),
    val checklist: List<String> = emptyList(),
    val cues: List<LessonCue> = emptyList()
)

data class MeditationStage(
    val id: String,
    val index: Int,
    val title: String,
    val subtitle: String,
    val goal: String,
    val lessons: List<MeditationLesson>
)

/**
 * 由易到难的冥想课程：4 个阶段、12 个条目。
 * 参考 Headspace Basics 1-3（每阶 10 段、10-15 分钟）、Medito 免费入门课（每段约 10 分钟）
 * 与 MBSR 八周结构（身体扫描 → 坐姿呼吸 → 情绪与压力 → 开放觉察），
 * 单次练习控制在 10-20 分钟，适合每天完成一项。
 */
object MeditationProgram {

    val stages: List<MeditationStage> = listOf(
        MeditationStage(
            id = "s1",
            index = 1,
            title = "起点 · 回到呼吸",
            subtitle = "第 1 - 3 天",
            goal = "知道冥想是什么，能把注意力放回呼吸 1 分钟以上",
            lessons = listOf(
                MeditationLesson(
                    id = "s1-read",
                    title = "什么是正念冥想",
                    subtitle = "先弄明白要练的是什么",
                    kind = LessonKind.Reading,
                    minutes = 5,
                    paragraphs = listOf(
                        "正念不是把脑子清空，也不是某种放松技巧。它是有意识地把注意力放在当下——呼吸、身体的感觉、听到的声音、正在升起的念头，并且不急着评判它们。",
                        "第一次练习时，你大概会在半分钟内走神。这不是失败，而是练习的开始：发现「我刚才走神了」的那一刻，觉察就已经回来了。冥想练的就是这个「回来」的动作。",
                        "每天 10 分钟，比周末一次 40 分钟更有效。把练习放在相对固定的时段——起床后、午休后或睡前——大脑会更快把它当成日常。",
                        "坐着就好，不需要盘腿。椅子、床沿、沙发都可以，只要脊背自然挺直、身体稳定、呼吸顺畅。"
                    ),
                    checklist = listOf(
                        "知道走神是正常现象，不是失败",
                        "准备好一个每天固定练习的时段",
                        "明白目标是「回来」，而不是「不走神」"
                    )
                ),
                MeditationLesson(
                    id = "s1-breath",
                    title = "十分钟呼吸锚定",
                    subtitle = "把注意力放在鼻尖",
                    kind = LessonKind.Practice,
                    minutes = 10,
                    intro = "最基础的练习：以呼吸为锚，走神了就回来。建议坐着完成，全程跟着提示即可。",
                    cues = listOf(
                        LessonCue(0.00f, "找一个稳定的坐姿，脊背自然挺直，肩膀放松，双手放在腿上。"),
                        LessonCue(0.08f, "轻轻闭上眼睛，先做三次深一点的呼吸，把身体里的紧张呼出去。"),
                        LessonCue(0.16f, "让呼吸回到自然节奏，把注意力放在鼻尖，感受空气进出。"),
                        LessonCue(0.30f, "不需要控制呼吸，只是跟着它。吸气时知道自己在吸气，呼气时知道自己在呼气。"),
                        LessonCue(0.45f, "如果走神了，没关系，温柔地把注意力带回呼吸，一次一次地回来。"),
                        LessonCue(0.60f, "试着数呼吸：每次呼气时在心里数一，数到十，再回到一。"),
                        LessonCue(0.75f, "现在把觉察扩展到整个身体，感受坐着的重量，和椅面接触的触感。"),
                        LessonCue(0.90f, "最后三次呼吸，慢慢地、清楚地呼吸。"),
                        LessonCue(0.97f, "动一动手指和脚趾，准备结束。")
                    )
                ),
                MeditationLesson(
                    id = "s1-posture",
                    title = "身体与坐姿",
                    subtitle = "先让身体安顿下来",
                    kind = LessonKind.Practice,
                    minutes = 12,
                    intro = "冥想从身体开始。这一节带你从脚到头松开多余的用力，让「坐得住」变得容易。",
                    cues = listOf(
                        LessonCue(0.00f, "坐在椅子前三分之一处，双脚平放地面，脊背自然挺直，不用力。"),
                        LessonCue(0.08f, "闭上眼睛，感受脚底与地面的接触，左右脚各停留几次呼吸。"),
                        LessonCue(0.18f, "感受大腿和椅面的接触，把身体的重量交给椅子。"),
                        LessonCue(0.28f, "把注意力放到肩膀，吸气时肩膀微微抬起，呼气时让它们自然落下。"),
                        LessonCue(0.38f, "松开下颌，让舌头自然放松，眉心舒展。"),
                        LessonCue(0.50f, "现在扫描整个身体，找出还在用力的地方：脖子、肚子、手指。"),
                        LessonCue(0.62f, "每找到一处，就在呼气时让它松一点，不需要一次到位。"),
                        LessonCue(0.74f, "回到呼吸，感受腹部随着呼吸起伏。"),
                        LessonCue(0.86f, "如果身体想动，先观察这个冲动，再决定要不要动。"),
                        LessonCue(0.95f, "慢慢睁开眼睛，保持这份松弛感。")
                    )
                )
            )
        ),
        MeditationStage(
            id = "s2",
            index = 2,
            title = "基础 · 与身体连接",
            subtitle = "第 4 - 6 天",
            goal = "能完成一次完整的身体扫描，不被走神带走太久",
            lessons = listOf(
                MeditationLesson(
                    id = "s2-read",
                    title = "走神不是失败",
                    subtitle = "理解练习中最常见的卡点",
                    kind = LessonKind.Reading,
                    minutes = 5,
                    paragraphs = listOf(
                        "几乎所有人都会走神。研究发现，人在清醒时约有近一半时间在想别的事，这不是缺陷，而是大脑的默认模式。",
                        "冥想不是要消灭念头，而是训练「发现—回来」的能力。你发现得越早，回来的次数越多，注意力就越稳。",
                        "常见的三个误区：一是用力压制念头，结果更紧张；二是评判自己「我果然不行」；三是追求特殊体验，比如平静、光、画面。",
                        "温和一点：走神了就回来，不追加任何评价。这种不带评判的回来，本身就是练习。"
                    ),
                    checklist = listOf(
                        "走神后不评判，只回来",
                        "不用力压制念头",
                        "不追求特殊体验"
                    )
                ),
                MeditationLesson(
                    id = "s2-scan",
                    title = "全身扫描",
                    subtitle = "从脚趾到头顶",
                    kind = LessonKind.Practice,
                    minutes = 15,
                    intro = "MBSR 的核心练习之一：按顺序感受身体各部位，把注意力从想法拉回感觉。可以坐着，也可以躺下。",
                    cues = listOf(
                        LessonCue(0.00f, "躺下或坐好，让身体被完整地支撑住，闭上眼睛。"),
                        LessonCue(0.06f, "做三次自然的深呼吸，然后让呼吸回到自己的节奏。"),
                        LessonCue(0.12f, "把注意力放到左脚脚趾，感受那里的温度、触感，或者没有感觉也可以。"),
                        LessonCue(0.20f, "慢慢移到左脚脚掌、脚踝、小腿，像一束温柔的光扫过。"),
                        LessonCue(0.30f, "现在换到右脚，从脚趾到小腿，同样只是感受，不需要改变什么。"),
                        LessonCue(0.40f, "来到腹部，感受呼吸时腹壁的起伏。"),
                        LessonCue(0.50f, "移到胸口和后背，注意有没有紧绷的地方。"),
                        LessonCue(0.60f, "到双手：手指、手掌、手腕，感受它们的温度。"),
                        LessonCue(0.70f, "肩膀、脖子、下颌，让这些容易用力的地方松一点。"),
                        LessonCue(0.80f, "最后到面部和头顶，感受整张脸的表情。"),
                        LessonCue(0.90f, "现在感受整个身体作为一个整体，安静地在这里。"),
                        LessonCue(0.97f, "动一动手指和脚趾，慢慢睁开眼睛。")
                    )
                ),
                MeditationLesson(
                    id = "s2-sound",
                    title = "声音与空间",
                    subtitle = "把觉察打开到四周",
                    kind = LessonKind.Practice,
                    minutes = 15,
                    intro = "不把注意力锁在一个点上，而是让声音自己来、自己走，练习开放式的觉察。",
                    cues = listOf(
                        LessonCue(0.00f, "坐好，闭上眼睛，先跟三次呼吸。"),
                        LessonCue(0.10f, "把注意力放到耳朵，不去找声音，只是等声音来找你。"),
                        LessonCue(0.22f, "最近的声音是什么？空调、风声、远处的车流，都可以。"),
                        LessonCue(0.34f, "不要给声音命名或评价，只是听它的强弱、远近、开始和结束。"),
                        LessonCue(0.46f, "注意声音之间的安静，那里也有空间。"),
                        LessonCue(0.58f, "如果开始想「这声音好吵」，把想法也当成声音，轻轻放下。"),
                        LessonCue(0.70f, "现在把觉察扩展到整个房间，感受身体占据的空间。"),
                        LessonCue(0.82f, "呼吸、声音、身体的感觉同时存在，不需要挑选其中一个。"),
                        LessonCue(0.92f, "最后回到呼吸，感受三次清楚的呼吸。"),
                        LessonCue(0.98f, "睁开眼睛，保持这份开阔。")
                    )
                )
            )
        ),
        MeditationStage(
            id = "s3",
            index = 3,
            title = "进阶 · 念头与情绪",
            subtitle = "第 7 - 9 天",
            goal = "能在情绪升起时观察到它，而不是被它推着走",
            lessons = listOf(
                MeditationLesson(
                    id = "s3-read",
                    title = "情绪不是敌人",
                    subtitle = "从对抗到容纳",
                    kind = LessonKind.Reading,
                    minutes = 6,
                    paragraphs = listOf(
                        "情绪本身没有好坏，它只是身体对事件的快速反应。真正让人疲惫的，常常是对情绪的二次反应：我不该焦虑、我怎么又生气了。",
                        "冥想里处理情绪的方式不是压下去，也不是跟着它编故事，而是：认出它、允许它在、感受它在身体里的位置。",
                        "可以给情绪命名：「这是担心」「这是委屈」。命名会让大脑从被淹没的状态，切换到观察的位置。",
                        "如果情绪太强烈，不必硬撑。睁开眼睛、感受双脚、喝口水，等稳定一些再继续。冥想不是忍耐比赛。"
                    ),
                    checklist = listOf(
                        "用命名代替压抑",
                        "在身体里定位情绪",
                        "太强烈时允许自己暂停"
                    )
                ),
                MeditationLesson(
                    id = "s3-label",
                    title = "标记念头",
                    subtitle = "看见大脑在做什么",
                    kind = LessonKind.Practice,
                    minutes = 15,
                    intro = "给念头贴一个简单标签，然后放它走。这一节能明显减少「被想法带走」的时间。",
                    cues = listOf(
                        LessonCue(0.00f, "坐好，闭上眼睛，先安顿在三次呼吸里。"),
                        LessonCue(0.10f, "把注意力放在呼吸上，等一个念头出现。"),
                        LessonCue(0.20f, "念头出现时，在心里轻轻标记：计划、回忆、担心、评价，选一个就好。"),
                        LessonCue(0.32f, "标记完就回到呼吸，不继续想下去。"),
                        LessonCue(0.44f, "如果发现自己在编故事，说明已经走远了，标记「想事情」，再回来。"),
                        LessonCue(0.56f, "注意念头来来去去，你不需要抓住任何一个。"),
                        LessonCue(0.68f, "现在试着不标记，只是看着念头像云一样飘过。"),
                        LessonCue(0.80f, "回到呼吸，感受此刻的安静。"),
                        LessonCue(0.90f, "还有最后一分钟，保持这个观察者的位置。"),
                        LessonCue(0.97f, "睁开眼睛，带着这份清醒。")
                    )
                ),
                MeditationLesson(
                    id = "s3-emotion",
                    title = "容纳情绪",
                    subtitle = "给难受留一点空间",
                    kind = LessonKind.Practice,
                    minutes = 18,
                    intro = "选一个最近让你不太舒服的小情绪，练习不逃开、也不被卷走。情绪过强时可随时停下。",
                    cues = listOf(
                        LessonCue(0.00f, "坐好，闭上眼睛，做三次缓慢的呼吸。"),
                        LessonCue(0.08f, "回想一件最近让你有点不舒服的小事，不要选最重的那件。"),
                        LessonCue(0.18f, "注意身体哪里先有反应：胸口、胃、喉咙，还是肩膀？"),
                        LessonCue(0.30f, "把注意力放在那个位置，感受它的形状、温度、重量。"),
                        LessonCue(0.42f, "给它一个名字：担心、委屈、烦躁，或者只是「不舒服」。"),
                        LessonCue(0.54f, "不要赶它走，试着在呼气时说：你可以在这里待一会儿。"),
                        LessonCue(0.66f, "如果开始编故事，标记「想事情」，回到身体的感觉。"),
                        LessonCue(0.76f, "注意情绪的变化，它是不是在变强、变弱，或换了位置？"),
                        LessonCue(0.86f, "现在把注意力扩展到整个身体，让情绪有一个更大的空间。"),
                        LessonCue(0.94f, "深呼吸三次，感受双脚和椅面，回到当下。"),
                        LessonCue(0.99f, "睁开眼睛。你刚才做到了不逃开。")
                    )
                )
            )
        ),
        MeditationStage(
            id = "s4",
            index = 4,
            title = "深入 · 慈心与日常",
            subtitle = "第 10 - 12 天",
            goal = "把练习里的觉察带回生活，形成稳定的日常习惯",
            lessons = listOf(
                MeditationLesson(
                    id = "s4-read",
                    title = "把觉察带回生活",
                    subtitle = "练习之外的 23 小时",
                    kind = LessonKind.Reading,
                    minutes = 6,
                    paragraphs = listOf(
                        "坐垫上的 20 分钟只是训练，真正的考场在生活里：排队、开会、被批评、哄孩子睡觉。",
                        "可以给自己设三个「觉察锚点」：早上刷牙时、午饭后走几步时、晚上躺下时。每次只做三次呼吸，把注意力放回身体。",
                        "还有一个好用的方法叫「三分钟呼吸空间」：第一分钟觉察此刻的感受，第二分钟把注意力集中到呼吸，第三分钟扩展到全身。",
                        "如果某天没练，不用补、不用自责，第二天继续就好。连续性比强度重要。"
                    ),
                    checklist = listOf(
                        "给自己设三个日常觉察锚点",
                        "学会三分钟呼吸空间",
                        "漏练一天不自责，第二天继续"
                    )
                ),
                MeditationLesson(
                    id = "s4-kindness",
                    title = "慈心练习",
                    subtitle = "对自己，也对别人",
                    kind = LessonKind.Practice,
                    minutes = 18,
                    intro = "用几句话，把善意依次送给自已、亲近的人、陌生人。走神时回到句子和胸口的感受。",
                    cues = listOf(
                        LessonCue(0.00f, "坐好，闭上眼睛，把一只手轻轻放在胸口。"),
                        LessonCue(0.08f, "做三次自然的呼吸，感受手掌的温度。"),
                        LessonCue(0.16f, "在心里对自己说：愿我平安，愿我健康，愿我自在。"),
                        LessonCue(0.26f, "如果说不出口，就先想象一个被照顾的画面。"),
                        LessonCue(0.36f, "想起一个你亲近的人，把同样的话送给他：愿你平安，愿你健康。"),
                        LessonCue(0.48f, "再想起一个你不太熟的人，同事、店员、路人，也可以送出这句话。"),
                        LessonCue(0.60f, "如果想到一个让你不舒服的人，不必勉强，先回到自己。"),
                        LessonCue(0.70f, "现在把这份善意扩展到所有和你一样，希望过得轻松一点的人。"),
                        LessonCue(0.82f, "回到自己的呼吸，感受胸口的温度。"),
                        LessonCue(0.92f, "最后三次呼吸，慢慢睁开眼睛。")
                    )
                ),
                MeditationLesson(
                    id = "s4-open",
                    title = "开放觉察",
                    subtitle = "什么都不用做",
                    kind = LessonKind.Practice,
                    minutes = 20,
                    intro = "不再选择对象，让呼吸、声音、身体感觉、念头自由来去。这是这一阶段最安静的一次练习。",
                    cues = listOf(
                        LessonCue(0.00f, "坐好，闭上眼睛，让身体稳定下来。"),
                        LessonCue(0.06f, "不用选择专注的对象，只是知道：现在在呼吸。"),
                        LessonCue(0.14f, "声音来了，知道；声音走了，知道。"),
                        LessonCue(0.22f, "身体有感觉，知道；感觉消失了，也知道。"),
                        LessonCue(0.32f, "念头升起，知道；不跟它走，也不赶它走。"),
                        LessonCue(0.42f, "如果发现自己被带走了，回来就好，不需要用力。"),
                        LessonCue(0.52f, "觉察本身像天空，念头和声音像云，来了又走。"),
                        LessonCue(0.62f, "不需要做到什么，也不需要变成什么。"),
                        LessonCue(0.72f, "让一切如其所是，你只是在这里。"),
                        LessonCue(0.82f, "注意此刻的安静、完整。"),
                        LessonCue(0.90f, "慢慢把注意力放回呼吸，感受三次完整的呼吸。"),
                        LessonCue(0.97f, "动一动手指，睁开眼睛，把这份安静带走。")
                    )
                )
            )
        )
    )

    val lessons: List<MeditationLesson> = stages.flatMap { it.lessons }

    fun lesson(id: String?): MeditationLesson? = lessons.firstOrNull { it.id == id }

    fun stageOf(id: String?): MeditationStage? =
        stages.firstOrNull { stage -> stage.lessons.any { it.id == id } }
}
