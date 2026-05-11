package com.exam.system.config;

import com.exam.system.enums.QuestionType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class QualityQuestionCatalog {

    private static final int TARGET_COUNT_PER_SUBJECT = 60;
    private static final List<String> DIFFICULTIES = List.of("EASY", "MEDIUM", "HARD");
    private static final List<String> SCENARIOS = List.of(
            "调试程序时",
            "阅读代码时",
            "课后复习时",
            "实验验证时",
            "排查故障时",
            "准备面试时",
            "设计模块时",
            "分析性能时",
            "定位异常时",
            "总结知识点时"
    );

    private QualityQuestionCatalog() {
    }

    static List<QuestionSeed> questions() {
        List<QuestionSeed> result = new ArrayList<>();
        for (SubjectSpec spec : specs()) {
            result.addAll(generateQuestions(spec));
        }
        return result;
    }

    private static List<SubjectSpec> specs() {
        return List.of(
                cLanguage(),
                javaProgramming(),
                pythonProgramming(),
                operatingSystem(),
                databasePrinciples(),
                computerOrganization(),
                computerNetwork(),
                dataStructure()
        );
    }

    private static List<QuestionSeed> generateQuestions(SubjectSpec spec) {
        List<QuestionSeed> result = new ArrayList<>();
        for (int index = 1; index <= spec.targetCount(); index++) {
            QuestionType type = resolveType(index);
            String difficulty = DIFFICULTIES.get((index - 1) % DIFFICULTIES.size());
            ChapterSpec chapter = spec.chapters().get((index - 1) % spec.chapters().size());
            result.add(buildQuestion(spec, chapter, index, type, difficulty));
        }
        return result;
    }

    private static QuestionSeed buildQuestion(SubjectSpec spec, ChapterSpec chapter, int index, QuestionType type, String difficulty) {
        return switch (type) {
            case SINGLE -> buildSingle(spec.subject(), chapter, index, difficulty);
            case MULTIPLE -> buildMultiple(spec.subject(), chapter, index, difficulty);
            case JUDGE -> buildJudge(spec.subject(), chapter, index, difficulty);
            case FILL_BLANK -> buildFillBlank(spec.subject(), chapter, index, difficulty);
            case SHORT_ANSWER -> buildShortAnswer(spec.subject(), chapter, index, difficulty);
        };
    }

    private static QuestionSeed buildSingle(String subject, ChapterSpec chapter, int index, String difficulty) {
        StatementSeed correct = chapter.truths().get((index - 1) % chapter.truths().size());
        List<StatementSeed> wrongs = rotateAndTake(chapter.myths(), index, 3);
        List<OptionMaterial> options = new ArrayList<>();
        options.add(new OptionMaterial(correct.text(), true, correct.reason()));
        wrongs.forEach(item -> options.add(new OptionMaterial(item.text(), false, item.reason())));
        Collections.rotate(options, index % options.size());

        List<OptionSeed> optionSeeds = new ArrayList<>();
        String correctLabel = "";
        StringBuilder analysis = new StringBuilder("本题考查").append(chapter.focus()).append("。");
        for (int i = 0; i < options.size(); i++) {
            String label = String.valueOf((char) ('A' + i));
            OptionMaterial option = options.get(i);
            optionSeeds.add(new OptionSeed(label, option.text(), option.correct()));
            if (option.correct()) {
                correctLabel = label;
                analysis.append(label).append("项正确，").append(option.reason()).append("。");
            } else {
                analysis.append(label).append("项错误，").append(option.reason()).append("。");
            }
        }

        String stem = formatStem(subject, chapter.name(), index, singlePrompt(index, chapter.focus()));
        return new QuestionSeed(
                stem,
                QuestionType.SINGLE.name(),
                subject,
                chapter.name(),
                difficulty,
                scoreFor(QuestionType.SINGLE, difficulty),
                analysis.toString(),
                jsonArray(List.of(correctLabel)),
                optionSeeds
        );
    }

    private static QuestionSeed buildMultiple(String subject, ChapterSpec chapter, int index, String difficulty) {
        List<StatementSeed> rights = rotateAndTake(chapter.truths(), index, 2);
        List<StatementSeed> wrongs = rotateAndTake(chapter.myths(), index + 1, 2);
        List<OptionMaterial> options = new ArrayList<>();
        rights.forEach(item -> options.add(new OptionMaterial(item.text(), true, item.reason())));
        wrongs.forEach(item -> options.add(new OptionMaterial(item.text(), false, item.reason())));
        Collections.rotate(options, index % options.size());

        List<OptionSeed> optionSeeds = new ArrayList<>();
        List<String> correctLabels = new ArrayList<>();
        StringBuilder analysis = new StringBuilder("本题考查").append(chapter.focus()).append("。");
        for (int i = 0; i < options.size(); i++) {
            String label = String.valueOf((char) ('A' + i));
            OptionMaterial option = options.get(i);
            optionSeeds.add(new OptionSeed(label, option.text(), option.correct()));
            if (option.correct()) {
                correctLabels.add(label);
                analysis.append(label).append("项正确，").append(option.reason()).append("。");
            } else {
                analysis.append(label).append("项错误，").append(option.reason()).append("。");
            }
        }

        String stem = formatStem(subject, chapter.name(), index, multiplePrompt(index, chapter.focus()));
        return new QuestionSeed(
                stem,
                QuestionType.MULTIPLE.name(),
                subject,
                chapter.name(),
                difficulty,
                scoreFor(QuestionType.MULTIPLE, difficulty),
                analysis.toString(),
                jsonArray(correctLabels),
                optionSeeds
        );
    }

    private static QuestionSeed buildJudge(String subject, ChapterSpec chapter, int index, String difficulty) {
        boolean chooseTruth = index % 2 == 0;
        StatementSeed statement = chooseTruth
                ? chapter.truths().get((index - 1) % chapter.truths().size())
                : chapter.myths().get((index - 1) % chapter.myths().size());
        String stem = formatStem(subject, chapter.name(), index, judgePrompt(index, statement.text()));
        String analysis = "本题考查" + chapter.focus() + "。题干判断为" + (chooseTruth ? "正确" : "错误") + "，因为" + statement.reason() + "。";
        return new QuestionSeed(
                stem,
                QuestionType.JUDGE.name(),
                subject,
                chapter.name(),
                difficulty,
                scoreFor(QuestionType.JUDGE, difficulty),
                analysis,
                jsonArray(List.of(chooseTruth ? "true" : "false")),
                List.of(
                        new OptionSeed("true", "正确", chooseTruth),
                        new OptionSeed("false", "错误", !chooseTruth)
                )
        );
    }

    private static QuestionSeed buildFillBlank(String subject, ChapterSpec chapter, int index, String difficulty) {
        FillSeed fill = chapter.fills().get((index - 1) % chapter.fills().size());
        String stem = formatStem(subject, chapter.name(), index, fillPrompt(index, fill.prompt()));
        return new QuestionSeed(
                stem,
                QuestionType.FILL_BLANK.name(),
                subject,
                chapter.name(),
                difficulty,
                scoreFor(QuestionType.FILL_BLANK, difficulty),
                fill.analysis(),
                jsonArray(fill.answers()),
                List.of()
        );
    }

    private static QuestionSeed buildShortAnswer(String subject, ChapterSpec chapter, int index, String difficulty) {
        ShortSeed item = chapter.shorts().get((index - 1) % chapter.shorts().size());
        String stem = formatStem(subject, chapter.name(), index, shortPrompt(index, item.prompt()));
        String analysis = item.analysis() + " 参考答案：" + item.referenceAnswer();
        return new QuestionSeed(
                stem,
                QuestionType.SHORT_ANSWER.name(),
                subject,
                chapter.name(),
                difficulty,
                scoreFor(QuestionType.SHORT_ANSWER, difficulty),
                analysis,
                jsonArray(List.of(item.referenceAnswer())),
                List.of()
        );
    }

    private static String formatStem(String subject, String chapter, int index, String body) {
        return "【" + subject + "】" + chapter + " 第" + index + "题：" + body;
    }

    private static String singlePrompt(int index, String focus) {
        String scenario = SCENARIOS.get((index - 1) % SCENARIOS.size());
        return switch ((index - 1) % 4) {
            case 0 -> "在" + scenario + "，关于" + focus + "，下列说法正确的是？";
            case 1 -> "下列关于" + focus + "的表述中，正确的是？";
            case 2 -> "若结合" + scenario + "理解" + focus + "，应选择哪一项？";
            default -> "围绕" + focus + "这一知识点，下列判断正确的是？";
        };
    }

    private static String multiplePrompt(int index, String focus) {
        String scenario = SCENARIOS.get((index + 2) % SCENARIOS.size());
        return switch ((index - 1) % 3) {
            case 0 -> "在" + scenario + "，关于" + focus + "，下列哪些说法正确？";
            case 1 -> "下列关于" + focus + "的说法中，正确的有哪几项？";
            default -> "围绕" + focus + "进行分析时，哪些表述是成立的？";
        };
    }

    private static String judgePrompt(int index, String statement) {
        String scenario = SCENARIOS.get((index + 4) % SCENARIOS.size());
        return "在" + scenario + "，判断下列说法是否正确：" + statement;
    }

    private static String fillPrompt(int index, String prompt) {
        String scenario = SCENARIOS.get((index + 1) % SCENARIOS.size());
        return "在" + scenario + "，请完成填空：" + prompt;
    }

    private static String shortPrompt(int index, String prompt) {
        String scenario = SCENARIOS.get((index + 3) % SCENARIOS.size());
        return "结合" + scenario + "，" + prompt;
    }

    private static BigDecimal scoreFor(QuestionType type, String difficulty) {
        BigDecimal base = switch (type) {
            case SINGLE, JUDGE -> BigDecimal.valueOf(2);
            case MULTIPLE, FILL_BLANK -> BigDecimal.valueOf(4);
            case SHORT_ANSWER -> BigDecimal.valueOf(10);
        };
        if ("MEDIUM".equals(difficulty)) {
            return base.add(BigDecimal.ONE);
        }
        if ("HARD".equals(difficulty)) {
            return base.add(BigDecimal.valueOf(2));
        }
        return base;
    }

    private static QuestionType resolveType(int index) {
        int slot = (index - 1) % 20;
        if (slot < 8) {
            return QuestionType.SINGLE;
        }
        if (slot < 12) {
            return QuestionType.MULTIPLE;
        }
        if (slot < 15) {
            return QuestionType.JUDGE;
        }
        if (slot < 18) {
            return QuestionType.FILL_BLANK;
        }
        return QuestionType.SHORT_ANSWER;
    }

    private static <T> List<T> rotateAndTake(List<T> source, int start, int count) {
        List<T> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add(source.get((start - 1 + i) % source.size()));
        }
        return result;
    }

    private static String jsonArray(List<String> values) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append('"').append(escape(values.get(i))).append('"');
        }
        builder.append(']');
        return builder.toString();
    }

    private static String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }

    private static SubjectSpec cLanguage() {
        return new SubjectSpec("C语言", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "基础语法",
                        "C 语言基础语法与控制流程",
                        List.of(
                                statement("switch 语句中如果某个 case 后面没有 break，程序会继续向后执行。", "break 用于阻止 case 贯穿执行，不写 break 时会继续执行后续分支。"),
                                statement("局部变量如果没有显式初始化，其初值是不确定的。", "自动存储期变量不会被系统自动清零，直接使用会带来未定义行为风险。"),
                                statement("sizeof 运算符求普通对象大小时，不会先执行对象本身的值计算。", "sizeof 关注的是类型或对象占用字节数，本身不是通过“运行对象”来得到结果。"),
                                statement("for 循环与 while 循环在表达能力上等价，关键区别主要在书写习惯和可读性。", "两者都能表达重复执行逻辑，只是 for 更适合已知迭代结构。")
                        ),
                        List.of(
                                statement("scanf 读取整型变量时可以省略取地址符 &。", "scanf 需要写入变量地址，读取普通整型时省略 & 会导致错误。"),
                                statement("任何局部变量在进入作用域时都会自动初始化为 0。", "只有静态存储期对象才会默认清零，普通局部变量不会。"),
                                statement("C 语言中 ++i 与 i++ 在任何表达式场景下都完全等价。", "两者求值时机不同，在复杂表达式中含义并不相同。"),
                                statement("if 条件中的表达式必须是 bool 类型，否则编译无法通过。", "C 语言会把非 0 当真、0 当假，并不要求必须是 bool。")
                        ),
                        List.of(
                                fill("字符串在 C 语言中通常以 ____ 作为结束标记。", List.of("\\0"), "C 字符串使用空字符 \\0 作为结束标记，因此字符数组长度要为它预留空间。"),
                                fill("在 switch 语句中，如果不希望落入后续分支，通常应写上 ____ 语句。", List.of("break"), "break 用于结束当前 case，避免继续执行后面的分支。"),
                                fill("读取一个 int 变量 x 时，scanf 的常见写法是 scanf(\"%d\", ____ )。", List.of("&x"), "scanf 需要传入变量地址，因此应写成 &x。")
                        ),
                        List.of(
                                shortAnswer("请说明 ++i 与 i++ 的区别，并给出一个它们不能随意混用的场景。", "++i 先自增再参与表达式求值，i++ 先参与表达式求值再自增。在单独成句时两者效果类似，但在赋值或函数参数等表达式场景下结果可能不同，例如 int a = i++; 与 int a = ++i; 得到的 a 不同。", "答题时应同时说明求值时机、结果差异以及在表达式中的影响。"),
                                shortAnswer("请简述 C 语言中未初始化局部变量的风险，以及为什么编程时应主动初始化。", "未初始化局部变量的值不确定，直接使用可能造成逻辑错误、随机输出甚至异常行为。主动初始化可以提高程序可预测性和可维护性，也便于调试。", "关键点是说明“值不确定”而不是简单写成“默认为 0”，并结合调试和可靠性分析。")
                        )
                ),
                new ChapterSpec(
                        "指针与数组",
                        "指针、数组与地址运算",
                        List.of(
                                statement("数组名在大多数表达式中会退化为指向首元素的指针。", "这正是数组与指针关系密切的原因之一，但数组名本身不是可修改指针变量。"),
                                statement("指针加 1 的步长与其所指向的数据类型大小相关。", "例如 int* 加 1 会跨过一个 int 所占的字节数，而不是固定加 1 个字节。"),
                                statement("把数组传递给函数时，形参接收的本质上是指向首元素的地址。", "函数形参无法直接得到完整数组副本，因此常需额外传入长度。"),
                                statement("二级指针常用于在函数内部修改一级指针的指向。", "若希望函数改变外部指针本身而不仅是其指向内容，通常需要传入指针的地址。")
                        ),
                        List.of(
                                statement("数组名是普通变量，因此可以执行 arr++ 修改它的指向。", "数组名不是可修改左值，不能像普通指针变量那样自增。"),
                                statement("任何不同类型的指针都可以直接解引用并保证安全。", "不同类型对象的内存解释方式不同，随意转换和解引用会带来风险。"),
                                statement("对未初始化指针执行 *p = 1 是安全的，只要编译通过即可。", "未初始化指针没有有效地址，解引用属于未定义行为。"),
                                statement("指针加 1 一定表示地址只增加 1 个字节。", "指针运算按所指类型大小移动，不是固定 1 字节。")
                        ),
                        List.of(
                                fill("用于声明“指向 int 的指针”的常见语法是 ____。", List.of("int *p", "int* p"), "指向 int 的指针可写为 int *p 或 int* p，本质都是声明一个元素类型为 int 的指针。"),
                                fill("若函数需要修改调用者中指针变量本身的值，通常应传入 ____。", List.of("二级指针", "指针的地址"), "修改外部指针本身需要把该指针的地址传进去，因此常用二级指针。"),
                                fill("数组作为函数参数传递时，通常还需要额外传入数组的 ____。", List.of("长度", "大小"), "函数形参拿到的是地址而不是完整数组长度，因此长度信息需要单独传入。")
                        ),
                        List.of(
                                shortAnswer("请说明数组名与指针变量的联系和区别。", "两者都能用于访问连续存储区域，数组名在很多表达式中会退化为首元素地址；但数组名不是可修改左值，不能被重新赋值，而指针变量本身可以改变指向。数组 sizeof 得到整个数组大小，而指针 sizeof 得到指针自身大小。", "答题要同时说明“能否修改指向”和“sizeof 结果不同”这两个常见考点。"),
                                shortAnswer("请简述为什么函数处理数组时通常需要同时传入数组长度。", "数组作为实参传递时会退化为地址，函数内部无法仅凭地址知道元素个数。若不额外传入长度，循环边界难以确定，容易造成越界访问。", "分析重点是数组退化为指针后长度信息丢失。")
                        )
                ),
                new ChapterSpec(
                        "动态内存管理",
                        "动态内存申请、释放与常见错误",
                        List.of(
                                statement("malloc 申请内存后，应先判断返回值是否为 NULL。", "内存申请失败时 malloc 会返回 NULL，直接使用会导致严重错误。"),
                                statement("realloc 可能返回新的地址，因此返回值应重新保存。", "如果仍继续使用旧地址变量，可能丢失新地址或产生悬空引用。"),
                                statement("free 释放指针后，将指针置为 NULL 有助于降低误用风险。", "这样可减少重复释放或继续误用旧地址的机会。"),
                                statement("calloc 与 malloc 的重要区别之一是 calloc 会把分配到的内存初始化为 0。", "calloc 会按字节清零，而 malloc 申请的内存内容未初始化。")
                        ),
                        List.of(
                                statement("同一块动态内存可以重复 free，多释放几次没有影响。", "重复释放会导致未定义行为，严重时会破坏堆管理结构。"),
                                statement("malloc 返回的内存默认就是全 0，因此不需要初始化。", "malloc 只负责分配空间，不保证内容为 0。"),
                                statement("realloc 失败时原来的内存块一定会自动释放。", "realloc 失败返回 NULL，但原指针通常仍然有效，不能直接丢掉。"),
                                statement("free 之后原指针仍可继续安全读写，只是效率变低。", "释放后继续访问属于悬空指针问题，是未定义行为。")
                        ),
                        List.of(
                                fill("用于释放动态内存的标准库函数是 ____。", List.of("free"), "释放由 malloc、calloc、realloc 获得的动态内存通常使用 free。"),
                                fill("申请 n 个 int 元素空间时，常见写法之一是 malloc(n * sizeof(____))。", List.of("int"), "按元素类型大小申请空间可以避免把字节数写死。"),
                                fill("指针指向的动态内存已被释放，但指针值仍未清空，这类问题通常称为 ____。", List.of("悬空指针", "野指针"), "释放后继续保留旧地址会形成悬空指针，后续访问很危险。")
                        ),
                        List.of(
                                shortAnswer("请说明内存泄漏与悬空指针的区别。", "内存泄漏是动态申请的内存在不再使用后没有释放，导致可用内存被无谓占用；悬空指针是指针所指向的内存已经失效，但指针本身仍保留旧地址。前者侧重资源丢失，后者侧重非法访问风险。", "答题时要分别说明“有没有释放”和“指针是否仍在被使用”。"),
                                shortAnswer("请简述使用 realloc 时为什么推荐先用临时指针接收返回值。", "因为 realloc 失败时会返回 NULL，而原内存通常仍然有效。若直接写成 p = realloc(p, newSize)，失败后原地址会丢失，既无法继续使用也无法正确释放。使用临时指针能避免这一问题。", "这里的核心是避免因为覆盖原指针而造成内存泄漏。")
                        )
                )
        ));
    }

    private static SubjectSpec javaProgramming() {
        return new SubjectSpec("Java程序设计", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "面向对象",
                        "封装、继承与多态",
                        List.of(
                                statement("方法重写体现的是运行时多态，而不是编译时多态。", "重写后的实际调用版本要在运行时根据对象真实类型决定。"),
                                statement("抽象类可以包含普通方法和成员变量，但不能直接实例化。", "抽象类的作用是提供抽象与复用基础，而不是直接 new 出对象。"),
                                statement("使用 private 修饰字段并通过方法访问，是实现封装的常见方式。", "这样可以控制外部读写逻辑，维持对象状态的一致性。"),
                                statement("子类构造对象时会先执行父类构造过程。", "对象初始化要先完成父类部分，再初始化子类自身内容。")
                        ),
                        List.of(
                                statement("静态方法也能像普通实例方法一样被重写。", "静态方法属于类，不参与基于对象实际类型的动态绑定。"),
                                statement("构造方法能够被子类继承，所以子类不需要定义自己的构造器。", "构造方法不会被继承，子类只是可以调用父类构造器。"),
                                statement("final 类最适合被大量继承，因为它限制更少。", "final 类的含义恰恰是不能再被继承。"),
                                statement("方法重载的选择一定在运行时根据对象真实类型决定。", "重载解析主要发生在编译期，依据参数列表而不是运行时对象类型。")
                        ),
                        List.of(
                                fill("Java 中表示“当前对象父类部分”的关键字是 ____。", List.of("super"), "super 常用于访问父类构造器、方法或成员。"),
                                fill("如果一个类不能再被继承，通常使用关键字 ____ 修饰。", List.of("final"), "final class 表示该类不能被其他类继续继承。"),
                                fill("子类通过关键字 ____ 继承父类。", List.of("extends"), "Java 单继承语法使用 extends。")
                        ),
                        List.of(
                                shortAnswer("请说明重写和重载的区别。", "重写发生在父子类之间，方法名、参数列表相同，返回类型兼容，用于实现运行时多态；重载发生在同一类或继承体系中，方法名相同但参数列表不同，属于编译期根据参数匹配选择调用版本。", "要点是“参数列表是否相同”和“多态绑定发生在编译期还是运行期”。"),
                                shortAnswer("请简述封装在 Java 面向对象设计中的作用。", "封装通过隐藏对象内部实现细节，只暴露必要接口，能够控制数据访问、降低耦合并提升可维护性。例如字段私有化后，可在 setter 中统一校验输入。", "解析时应点出“隐藏实现”和“控制访问”两个核心价值。")
                        )
                ),
                new ChapterSpec(
                        "集合框架",
                        "List、Set、Map 及迭代访问",
                        List.of(
                                statement("ArrayList 的底层是动态数组，适合按索引随机访问。", "数组连续存储决定了它随机访问快，但中间插入删除代价较高。"),
                                statement("HashSet 不允许存放重复元素。", "Set 的语义本身就是元素不重复，HashSet 通过哈希与 equals/hashCode 判重。"),
                                statement("HashMap 允许一个 null 键以及多个 null 值。", "这是 HashMap 的常见特性之一，但并非所有 Map 实现都如此。"),
                                statement("使用 Iterator 的 remove 方法删除当前遍历元素，是比直接操作集合更安全的做法。", "它能与迭代状态保持一致，避免并发修改问题。")
                        ),
                        List.of(
                                statement("LinkedList 按下标随机访问一定比 ArrayList 更快。", "LinkedList 随机访问需要顺链查找，通常不如 ArrayList。"),
                                statement("Map 是 Collection 的直接子接口，因此可直接当作集合元素列表遍历。", "Map 与 Collection 是并列体系，不是继承关系。"),
                                statement("HashSet 会自动保持插入顺序。", "保持插入顺序的是 LinkedHashSet，HashSet 本身不保证顺序。"),
                                statement("在 foreach 遍历时直接调用集合的 remove 删除元素，永远不会出问题。", "这很容易触发 ConcurrentModificationException。")
                        ),
                        List.of(
                                fill("用于保存“键值对”映射关系的常见接口是 ____。", List.of("Map"), "Map 用于组织 key-value 形式的数据。"),
                                fill("如果既希望元素不重复，又希望保持插入顺序，常见实现类可以使用 ____。", List.of("LinkedHashSet"), "LinkedHashSet 在 HashSet 的基础上维护了插入顺序。"),
                                fill("在迭代集合时，若要安全删除当前元素，通常调用迭代器的 ____ 方法。", List.of("remove"), "Iterator.remove() 会与当前迭代状态保持一致。")
                        ),
                        List.of(
                                shortAnswer("请比较 ArrayList 与 LinkedList 的适用场景。", "ArrayList 底层是动态数组，随机访问快，适合读多写少或频繁按索引访问的场景；LinkedList 底层是链表，插入删除特定位置元素更灵活，但随机访问慢，更适合频繁在首尾或已知节点附近插入删除的场景。", "答题时不要简单写“链表插入快”，要结合是否已定位到节点、是否需要随机访问来分析。"),
                                shortAnswer("请说明为什么在使用 HashSet 或 HashMap 时应正确重写 equals 和 hashCode。", "这两个方法决定了对象在哈希容器中的比较与存放位置。如果逻辑相等的对象 hashCode 不一致，可能导致重复元素无法识别或查找失败；如果 equals 逻辑不正确，也会破坏集合语义。", "分析应围绕“判重”和“定位桶位置”展开。")
                        )
                ),
                new ChapterSpec(
                        "异常与IO",
                        "异常机制、资源管理与输入输出",
                        List.of(
                                statement("finally 代码块通常会执行，即使 try 或 catch 中出现了 return。", "只要 JVM 未被强制终止，finally 一般都会执行。"),
                                statement("try-with-resources 可自动关闭实现了 AutoCloseable 的资源。", "这是它存在的重要价值，能减少忘记关闭资源的问题。"),
                                statement("IOException 属于受检异常，通常需要显式处理或继续抛出。", "编译器会检查受检异常的处理情况。"),
                                statement("字节流适合处理二进制数据，字符流更适合处理文本。", "二者关注的数据单位不同，使用场景也不同。")
                        ),
                        List.of(
                                statement("所有异常都属于运行时异常，因此都不需要处理。", "Java 异常分为受检异常和运行时异常两大类。"),
                                statement("关闭流资源只是性能优化，不关闭也不会带来资源问题。", "文件句柄、网络连接等资源若不关闭可能造成泄漏。"),
                                statement("FileReader 可以无差别地高效处理任意二进制文件。", "字符流面向文本，处理二进制数据应优先考虑字节流。"),
                                statement("finally 一定不会在 return 之后执行。", "绝大多数情况下 finally 都会在方法真正返回前执行。")
                        ),
                        List.of(
                                fill("Java 7 引入的、可自动关闭资源的语法结构是 ____。", List.of("try-with-resources"), "try-with-resources 能自动关闭实现了 AutoCloseable 的对象。"),
                                fill("处理文本文件时，和 FileInputStream 相比，更适合的字符流类之一是 ____。", List.of("FileReader"), "读取文本内容时，字符流能按字符语义处理数据。"),
                                fill("用于表示输入输出异常的常见受检异常类是 ____。", List.of("IOException"), "文件与网络 IO 相关问题常通过 IOException 及其子类体现。")
                        ),
                        List.of(
                                shortAnswer("请说明 try-with-resources 相比传统 finally 关闭资源的优势。", "它把资源关闭逻辑交给语言机制处理，代码更简洁，也更不容易遗漏。多个资源可统一声明，编译器会在作用域结束时按逆序关闭；若同时出现业务异常和关闭异常，异常链也更清晰。", "回答时应覆盖“代码简洁”“不易遗漏”“异常处理更规范”这几个点。"),
                                shortAnswer("请简述受检异常与运行时异常的区别。", "受检异常要求在编译期显式处理或声明抛出，通常表示外部环境或可预期失败；运行时异常继承自 RuntimeException，多反映程序设计错误，如空指针、数组越界等，编译器不强制处理。", "不要只写“一个需要处理，一个不需要”，要结合异常含义分析。")
                        )
                )
        ));
    }

    private static SubjectSpec pythonProgramming() {
        return new SubjectSpec("Python程序设计", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "数据类型与容器",
                        "列表、元组、字典和集合",
                        List.of(
                                statement("列表是可变序列，支持按下标访问和就地修改元素。", "列表的可变性使其适合频繁增删改的场景。"),
                                statement("字典适合表达键值映射关系。", "通过键快速定位值是字典的核心用途。"),
                                statement("集合中的元素不能重复。", "集合常用于去重和成员测试。"),
                                statement("元组创建后通常不能就地修改其中元素。", "元组是不可变序列，适合作为稳定数据记录。")
                        ),
                        List.of(
                                statement("字典中的键必须按照插入顺序自动排序。", "字典保留插入顺序不等于自动排序，排序需额外操作。"),
                                statement("集合天然支持通过整数下标访问第几个元素。", "集合是无序容器，没有按下标访问的语义。"),
                                statement("元组与列表一样都可以直接 append 新元素。", "元组不可变，没有 append 这类就地增改方法。"),
                                statement("列表推导式的结果一定是集合对象。", "列表推导式默认生成的是 list。")
                        ),
                        List.of(
                                fill("Python 中用于保存键值对映射的内置类型是 ____。", List.of("dict"), "dict 是 Python 的字典类型，用于保存键值映射。"),
                                fill("若希望去除列表中的重复元素，可以借助内置类型 ____。", List.of("set"), "set 不允许重复元素，因此常被用于去重。"),
                                fill("列表是 ____（可变/不可变）序列。", List.of("可变"), "列表支持 append、pop、赋值替换等操作，因此属于可变序列。")
                        ),
                        List.of(
                                shortAnswer("请比较列表、元组和集合的主要区别。", "列表有序且可变，适合保存可重复、需要按位置访问的数据；元组有序但不可变，适合表示结构稳定的数据记录；集合无序且元素不重复，适合去重和成员判断。", "答题应从“是否有序、是否可变、是否允许重复”三个维度展开。"),
                                shortAnswer("请说明为什么字典键通常要求是不可变对象。", "字典依赖键的哈希值定位存储位置。如果键对象在使用过程中可变，哈希值或相等性判断可能发生变化，进而破坏字典查找与存储的一致性。", "核心是说明哈希定位与对象稳定性的关系。")
                        )
                ),
                new ChapterSpec(
                        "函数与模块",
                        "函数定义、参数传递与模块复用",
                        List.of(
                                statement("函数可以通过 return 返回结果，也可以不显式返回值。", "未显式 return 时，Python 会返回 None。"),
                                statement("默认参数如果是可变对象，使用时需要格外小心。", "可变默认参数会在多次调用之间共享，容易引发意外状态。"),
                                statement("模块的作用之一是组织可复用代码。", "把相关函数、类和常量放到模块中有利于复用和维护。"),
                                statement("关键字参数可以提升函数调用时的可读性。", "显式写出参数名后，更容易看清每个实参对应的含义。")
                        ),
                        List.of(
                                statement("Python 函数必须显式写明返回值类型，否则函数无法运行。", "Python 不要求像静态语言那样必须声明返回值类型。"),
                                statement("import 一个模块后，其中的代码不会被执行，只会加载函数定义。", "模块在首次导入时会执行顶层代码。"),
                                statement("默认参数每次调用函数时都会重新创建，因此不会共享状态。", "可变默认参数恰恰会共享同一对象。"),
                                statement("关键字参数只能出现在位置参数之前。", "通常是位置参数在前、关键字参数在后。")
                        ),
                        List.of(
                                fill("如果函数没有显式 return，Python 默认返回 ____。", List.of("None"), "Python 函数没有显式返回值时会返回 None。"),
                                fill("导入模块 math 后，调用平方根函数的常见写法是 math.____(x)。", List.of("sqrt"), "math.sqrt 用于求平方根。"),
                                fill("为了避免可变默认参数共享状态，常见做法是先把默认值设为 ____。", List.of("None"), "把默认值设为 None，再在函数体内创建新对象，是常见安全写法。")
                        ),
                        List.of(
                                shortAnswer("请解释为什么“可变默认参数”是 Python 中的常见陷阱。", "默认参数对象只在函数定义阶段创建一次。如果它是列表、字典等可变对象，多次调用函数时会共享同一个对象，从而把上一次调用留下的修改带到下一次调用中。常见规避方式是把默认值设为 None，再在函数体内初始化。", "这里要强调“定义阶段创建一次”，这是问题根源。"),
                                shortAnswer("请简述模块化编程对 Python 项目的意义。", "模块化可以把不同职责的代码拆分到不同文件中，提升复用性、可读性和协作效率，也便于测试与维护。通过 import 机制还能清晰组织依赖关系。", "答题时可从“复用”“可维护性”“协作开发”三个角度展开。")
                        )
                ),
                new ChapterSpec(
                        "面向对象与异常",
                        "类、对象、继承与异常处理",
                        List.of(
                                statement("self 用于表示当前对象实例。", "实例方法通过 self 访问对象自身属性和其他实例方法。"),
                                statement("子类可以通过 super() 调用父类方法。", "super() 是在继承体系中访问父类实现的常用方式。"),
                                statement("try-except 可以捕获并处理运行过程中出现的异常。", "异常处理能避免程序因某些错误立即崩溃。"),
                                statement("finally 代码块常用于释放文件句柄等资源。", "无论是否出现异常，finally 通常都应执行清理工作。")
                        ),
                        List.of(
                                statement("Python 中定义实例方法时可以完全省略 self，解释器会自动补齐。", "实例方法第一个形参需要显式声明接收实例对象。"),
                                statement("except 块只能捕获一种固定异常类型，不能分类处理。", "Python 可以写多个 except 分别处理不同异常。"),
                                statement("super() 只能在多继承场景下使用，单继承中没有意义。", "单继承中同样常用 super() 访问父类逻辑。"),
                                statement("抛出异常后 finally 块一定不会再执行。", "绝大多数情况下 finally 仍然会执行。")
                        ),
                        List.of(
                                fill("在 Python 类的实例方法定义中，第一个参数通常命名为 ____。", List.of("self"), "self 只是约定俗成的名字，但最常用、也最易读。"),
                                fill("要主动抛出一个异常，常使用关键字 ____。", List.of("raise"), "raise 用于显式抛出异常对象。"),
                                fill("在继承体系中调用父类实现的常见写法是 ____()。", List.of("super"), "super() 返回一个用于访问父类实现的代理对象。")
                        ),
                        List.of(
                                shortAnswer("请说明 Python 中 try-except-else-finally 的执行逻辑。", "try 中放可能出错的代码；若发生匹配异常则进入 except；若 try 正常结束且没有异常，则可执行 else；finally 通常无论是否异常都会执行，适合做资源释放。", "答题时应说明各代码块各自的触发条件，而不是只写关键字作用。"),
                                shortAnswer("请简述面向对象编程中继承的作用与风险。", "继承能够复用父类已有属性与方法，减少重复代码，并支持在子类中扩展行为。但继承层次过深会增加理解与维护成本，也可能造成父子类耦合过强，因此应优先表达“is-a”关系。", "解析时既要写优点，也要说明设计滥用继承的风险。")
                        )
                )
        ));
    }

    private static SubjectSpec operatingSystem() {
        return new SubjectSpec("操作系统", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "进程与线程",
                        "进程、线程与调度基本概念",
                        List.of(
                                statement("进程是资源分配的基本单位，线程是 CPU 调度的基本单位。", "这是操作系统中区分进程与线程作用的经典表述。"),
                                statement("同一进程中的多个线程通常共享该进程的地址空间和大部分资源。", "线程共享进程资源，但也各自拥有独立的程序计数器和栈。"),
                                statement("上下文切换会带来一定的时间开销。", "保存和恢复运行现场都需要消耗系统资源。"),
                                statement("时间片轮转调度强调公平地给多个就绪任务分配处理机时间。", "每个进程轮流获得时间片是其核心思想。")
                        ),
                        List.of(
                                statement("线程切换一定比进程切换慢，因为线程信息更多。", "通常线程切换开销更小，因为共享更多资源。"),
                                statement("同一进程的线程之间完全不能共享数据。", "恰恰相反，共享进程地址空间是线程的重要特征。"),
                                statement("进程创建后只能处于运行态，不会进入就绪态或阻塞态。", "进程在生命周期中会经历多种状态转换。"),
                                statement("抢占式调度的含义是进程永远不会被操作系统强制剥夺 CPU。", "抢占式调度就是允许系统在需要时中断当前进程。")
                        ),
                        List.of(
                                fill("在操作系统中，____通常被视为 CPU 调度的基本单位。", List.of("线程"), "现代操作系统通常以线程作为调度单位。"),
                                fill("时间片轮转调度算法中，用于限制进程连续运行时间的量称为 ____。", List.of("时间片"), "时间片长度直接影响系统响应性和切换开销。"),
                                fill("进程因等待某个事件而暂时不能运行时，会进入 ____ 态。", List.of("阻塞", "等待"), "等待 IO 或资源时，进程会从运行或就绪态转入阻塞态。")
                        ),
                        List.of(
                                shortAnswer("请比较进程和线程的主要区别。", "进程拥有独立的地址空间和资源，是资源分配的基本单位；线程隶属于进程，共享进程资源，是调度执行的基本单位。进程间切换和通信代价较大，线程切换和协作通常更轻量，但也更容易产生同步问题。", "回答时应覆盖“资源拥有”“调度单位”和“切换开销”三个方面。"),
                                shortAnswer("请说明时间片轮转调度的优点与局限。", "它实现简单、响应较快，适合交互式系统；但如果时间片过小，会带来频繁切换开销，过大又会降低响应性。因此时间片选择需要在公平性与系统开销之间折中。", "分析要体现“时间片过大/过小”的双向影响。")
                        )
                ),
                new ChapterSpec(
                        "内存管理",
                        "分页、虚拟内存与页面置换",
                        List.of(
                                statement("虚拟内存技术可以让程序看到的地址空间大于实际物理内存。", "它通过地址映射把逻辑地址转换为物理地址，实现按需装入。"),
                                statement("分页管理能够减少外部碎片问题。", "固定大小页面避免了可变分区带来的大量外部碎片。"),
                                statement("页面置换算法的目标之一是尽量减少缺页次数。", "缺页越少，程序运行效率通常越高。"),
                                statement("TLB 的作用是缓存部分页表项，以加快地址转换。", "TLB 命中时可减少访问内存页表的开销。")
                        ),
                        List.of(
                                statement("分页管理可以彻底消除内部碎片。", "固定大小页面仍可能导致页内未用空间，即内部碎片。"),
                                statement("只要使用了虚拟内存，程序运行时就永远不会缺页。", "如果访问页面尚未装入主存，仍然会产生缺页。"),
                                statement("页面置换算法只影响 CPU 运算结果，不影响内存访问效率。", "置换策略直接影响缺页率和访问性能。"),
                                statement("TLB 存放的是整个进程的代码和数据。", "TLB 存的是页表映射项，而不是程序本身内容。")
                        ),
                        List.of(
                                fill("把逻辑地址映射到物理地址时，为提高速度常使用硬件缓存 ____。", List.of("TLB"), "TLB 是快表，用来缓存常用页表项。"),
                                fill("当访问的页面不在主存中时，会发生 ____ 中断。", List.of("缺页"), "缺页中断会触发操作系统把页面从外存调入主存。"),
                                fill("FIFO、LRU 等算法主要用于解决页面 ____ 问题。", List.of("置换"), "当主存空间不足时，需要选择一个页面换出。")
                        ),
                        List.of(
                                shortAnswer("请说明分页管理相对连续分配的优势。", "分页把内存划分为固定大小页面，便于离散分配，从而减少外部碎片，也支持虚拟内存和按页调度。程序的逻辑地址空间可以与物理地址空间分离，提高内存利用率与灵活性。", "这里应突出“离散分配”“减少外部碎片”和“支持虚拟内存”。"),
                                shortAnswer("请简述 LRU 页面置换算法的基本思想。", "LRU 认为最近最久未被使用的页面在未来一段时间内再次使用的可能性较低，因此在需要换页时优先淘汰这类页面。它利用了程序访问的局部性原理，但精确实现成本较高。", "分析时应说明“最近最久未使用”和“局部性原理”之间的关系。")
                        )
                ),
                new ChapterSpec(
                        "文件系统与同步",
                        "文件系统组织、临界区与进程同步",
                        List.of(
                                statement("临界区问题的核心是保证多个执行流互斥访问共享资源。", "只有解决互斥、推进和有限等待等问题，临界区设计才是正确的。"),
                                statement("信号量既可用于互斥，也可用于同步。", "互斥信号量与计数信号量都是常见用法。"),
                                statement("文件系统为用户提供了按文件名组织和管理持久数据的方式。", "它屏蔽了底层磁盘细节，提供统一访问接口。"),
                                statement("死锁发生的前提之一是资源请求形成循环等待。", "循环等待是死锁四个必要条件之一。")
                        ),
                        List.of(
                                statement("只要多个进程都能访问共享变量，就一定不会发生竞争条件。", "缺少同步机制时，竞争条件恰恰更容易出现。"),
                                statement("二元信号量只能用于记录资源数量，不能实现互斥。", "二元信号量最常见的作用之一就是互斥访问。"),
                                statement("文件系统中的目录只能存放普通文件，不能再包含子目录。", "层次目录结构本就允许目录嵌套。"),
                                statement("死锁一旦出现，操作系统一定能自动且无代价地恢复。", "死锁检测、预防、避免或恢复通常都存在成本。")
                        ),
                        List.of(
                                fill("用于描述多个进程因争夺共享资源而相互等待的现象称为 ____。", List.of("死锁"), "死锁是多个进程互相等待对方占有资源而无法继续推进的状态。"),
                                fill("在同步原语中，常把对共享资源的互斥访问区域称为 ____。", List.of("临界区"), "临界区是一次只能允许一个执行流进入的关键代码段。"),
                                fill("P 操作和 V 操作通常与 ____ 机制配合出现。", List.of("信号量"), "P/V 操作是经典信号量同步原语。")
                        ),
                        List.of(
                                shortAnswer("请说明互斥与同步的区别。", "互斥关注的是“同一时刻只能有一个执行流进入关键区域”，用于避免共享资源被并发破坏；同步关注的是“先后次序的协调”，例如生产者必须先生产、消费者才能取用。两者常同时出现，但解决的问题不同。", "答题要写清“排他访问”和“时序协作”这两个关键词。"),
                                shortAnswer("请简述死锁产生的四个必要条件。", "死锁产生通常需要同时满足互斥、请求与保持、不可剥夺和循环等待四个条件。破坏其中任意一个条件，都可以从理论上阻止死锁发生。", "不要只罗列名称，至少要简要说明每个条件的含义。")
                        )
                )
        ));
    }

    private static SubjectSpec databasePrinciples() {
        return new SubjectSpec("数据库原理", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "关系模型与范式",
                        "关系模型基本概念与规范化",
                        List.of(
                                statement("关系模型中的一行通常对应一个元组。", "关系、元组、属性是关系模型的基本术语。"),
                                statement("规范化设计的目标之一是减少数据冗余和更新异常。", "范式约束能改善结构设计质量。"),
                                statement("主键用于唯一标识关系中的一个元组。", "主键不能取重复值，其核心作用是唯一标识记录。"),
                                statement("第三范式要求在满足第二范式的基础上消除非主属性对码的传递依赖。", "这正是 3NF 的经典定义。")
                        ),
                        List.of(
                                statement("关系模型中的属性顺序不同，会改变关系的逻辑含义。", "关系模型关注属性集合及其含义，不以属性排列顺序作为本质区分。"),
                                statement("只要表中有主键，就一定已经满足第三范式。", "有主键只是基础条件，是否满足 3NF 还要分析依赖关系。"),
                                statement("一个关系模式中可以出现完全相同的两个元组。", "关系模型中元组应当是不可重复的。"),
                                statement("范式越高越一定意味着查询效率越高。", "规范化与性能之间需要平衡，范式高并不代表所有场景都更高效。")
                        ),
                        List.of(
                                fill("在关系模型中，用于唯一标识元组的属性或属性组称为 ____。", List.of("主键"), "主键是最常见的唯一标识方式。"),
                                fill("第三范式通常简写为 ____。", List.of("3NF"), "数据库设计中常用 NF 作为范式缩写。"),
                                fill("规范化设计的重要目标之一是减少数据 ____。", List.of("冗余"), "减少重复存储能降低更新异常风险。")
                        ),
                        List.of(
                                shortAnswer("请解释为什么规范化能够减少更新异常。", "当同一事实在多处重复存储时，修改其中一处而忘记修改其他位置，就会出现更新异常。规范化通过拆分关系、明确依赖关系，降低同一信息的重复保存，从而减少插入、删除和修改异常。", "解析应围绕“重复事实”和“三类异常”展开。"),
                                shortAnswer("请简述主键、候选键和外键的区别。", "候选键是能唯一标识元组的最小属性集；主键是从候选键中选定的一个作为主要标识；外键用于建立表与表之间的引用关系，它的取值通常应参照另一张表的主键或候选键。", "答题时应体现“唯一标识”和“引用约束”两个层面。")
                        )
                ),
                new ChapterSpec(
                        "SQL查询",
                        "选择、连接、分组与子查询",
                        List.of(
                                statement("WHERE 子句用于在分组之前过滤行。", "WHERE 先对原始行筛选，再进入分组或聚合阶段。"),
                                statement("INNER JOIN 返回满足连接条件的记录组合。", "只有在连接条件成立时，两表记录才会被拼接返回。"),
                                statement("GROUP BY 常与聚合函数配合使用。", "按组统计是 GROUP BY 的核心用途。"),
                                statement("ORDER BY 用于对查询结果进行排序。", "排序默认升序，也可以显式指定 DESC。")
                        ),
                        List.of(
                                statement("HAVING 和 WHERE 完全等价，只是写法不同。", "HAVING 主要作用于分组后的结果，WHERE 作用于分组前的行。"),
                                statement("SELECT 查询时必须同时写 GROUP BY，否则任何聚合函数都不能使用。", "没有 GROUP BY 时也可以对整个结果集做聚合。"),
                                statement("LEFT JOIN 只返回右表中存在匹配的记录。", "LEFT JOIN 会保留左表全部记录。"),
                                statement("ORDER BY 只能对表中的原始列排序，不能对表达式结果排序。", "很多数据库都支持按表达式或别名排序。")
                        ),
                        List.of(
                                fill("用于统计记录数量的常见聚合函数是 ____。", List.of("COUNT"), "COUNT 常用于统计行数或非空值数量。"),
                                fill("如果要保留左表全部记录，常使用 ____ JOIN。", List.of("LEFT"), "LEFT JOIN 会保留左表行，即使右表没有匹配记录。"),
                                fill("按部门分组统计平均工资时，通常需要使用 ____ 子句。", List.of("GROUP BY"), "GROUP BY 用于把记录按字段划分成多个组。")
                        ),
                        List.of(
                                shortAnswer("请说明 WHERE 与 HAVING 的区别。", "WHERE 作用于分组前的原始行，常用于过滤单条记录；HAVING 作用于分组后的结果，常用于过滤聚合后的组。例如统计每个部门人数后，筛选人数大于 10 的部门，应使用 HAVING。", "答题时最好结合“分组前/分组后”的时机差异说明。"),
                                shortAnswer("请简述 INNER JOIN 与 LEFT JOIN 的差异。", "INNER JOIN 只返回满足连接条件的匹配记录；LEFT JOIN 会保留左表全部记录，对右表无匹配的部分以 NULL 补齐。选择哪一种取决于业务是否允许一侧缺失匹配。", "解析应突出“是否保留左表未匹配行”。")
                        )
                ),
                new ChapterSpec(
                        "事务与索引",
                        "事务特性、并发控制与索引优化",
                        List.of(
                                statement("事务的原子性要求事务中的操作要么全部成功，要么全部失败回滚。", "这是 ACID 中 Atomicity 的含义。"),
                                statement("索引能够减少某些查询的扫描范围，从而提升检索效率。", "合理索引可以降低磁盘或页访问成本。"),
                                statement("可重复读隔离级别的目标之一是降低同一事务内多次读取结果不一致的问题。", "隔离级别越高，通常并发问题越少，但代价也可能更高。"),
                                statement("联合索引的有效利用通常与查询条件的最左前缀有关。", "很多数据库都遵循最左前缀匹配原则。")
                        ),
                        List.of(
                                statement("只要建立索引，任何查询都会无条件变快。", "索引也有维护成本，且不一定适合所有查询。"),
                                statement("事务隔离级别越高，系统并发性能一定越好。", "更高隔离通常意味着更强约束和更多开销。"),
                                statement("原子性和持久性表达的是同一件事。", "原子性强调成败一体，持久性强调提交后结果可保存。"),
                                statement("联合索引中，查询条件可以完全跳过最左列而仍保持同样效果。", "跳过最左列往往会削弱索引利用效果。")
                        ),
                        List.of(
                                fill("事务具有原子性、一致性、隔离性和 ____ 四个基本特性。", List.of("持久性"), "ACID 中的 D 表示 Durability，即持久性。"),
                                fill("数据库中常见的树形索引结构之一是 ____ 树。", List.of("B+", "B+"), "关系数据库中大量索引实现采用 B+ 树结构。"),
                                fill("多个事务并发执行时，为防止脏读、不可重复读等问题，可通过设置事务 ____ 级别控制。", List.of("隔离"), "隔离级别用来平衡一致性需求与并发性能。")
                        ),
                        List.of(
                                shortAnswer("请说明 ACID 中原子性与持久性的区别。", "原子性关注事务执行过程中的“整体成败一致”，即事务中操作不能只做一半；持久性关注事务成功提交后的结果要被可靠保存，即使系统故障也不能轻易丢失。", "不要把提交后的保存问题和执行中的回滚问题混为一谈。"),
                                shortAnswer("请简述为什么索引并不是越多越好。", "索引虽然能提升查询速度，但会占用额外存储空间，并增加插入、删除、更新时维护索引的成本。过多索引还可能让优化器选择更复杂，甚至影响整体性能，因此要结合查询场景和数据分布设计。", "回答时应同时写到“查询收益”和“维护代价”。")
                        )
                )
        ));
    }

    private static SubjectSpec computerOrganization() {
        return new SubjectSpec("计算机组成原理", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "数据表示",
                        "进制、补码与浮点数表示",
                        List.of(
                                statement("补码表示的优点之一是加减法可以统一由加法器处理。", "这是计算机采用补码表示有符号整数的重要原因。"),
                                statement("同一位宽下，补码表示的范围通常包含一个额外的最小负数。", "例如 8 位补码可表示 -128 到 127。"),
                                statement("字符编码方案用于规定字符与二进制数之间的对应关系。", "ASCII、Unicode 等都属于编码方案。"),
                                statement("浮点数表示能够在较大范围内表示实数，但会带来精度误差。", "尾数位数有限，因此某些十进制小数无法精确表示。")
                        ),
                        List.of(
                                statement("原码、反码和补码在计算机中进行加法运算时完全没有差别。", "补码的优势恰恰在于统一了加减法处理方式。"),
                                statement("补码中最高位只是普通数值位，与符号无关。", "在有符号补码表示中，最高位承担符号相关意义。"),
                                statement("浮点数一定能精确表示所有十进制小数。", "许多十进制小数在二进制中是无限循环，无法精确表示。"),
                                statement("ASCII 编码可以覆盖世界上所有文字字符。", "ASCII 只能表示有限的英文字符和控制字符。")
                        ),
                        List.of(
                                fill("在有符号整数表示中，计算机常采用 ____ 码进行运算。", List.of("补"), "补码便于统一实现加减法，是主流整数表示方式。"),
                                fill("十进制数在计算机内部最终都要转换成 ____ 进制形式存储。", List.of("二"), "计算机底层以二进制处理和存储信息。"),
                                fill("由于尾数位数有限，浮点数运算常会出现 ____ 误差。", List.of("舍入", "精度"), "浮点数无法精确覆盖所有实数，因此会有舍入误差。")
                        ),
                        List.of(
                                shortAnswer("请说明补码为什么适合计算机实现有符号整数运算。", "补码把减法转化为加法，硬件只需一个加法器即可完成大多数整数加减运算；同时补码中 0 的表示唯一，便于电路实现和状态判断。因此补码比原码、反码更适合机器运算。", "答题时要点出“统一加减法”和“0 表示唯一”两个经典理由。"),
                                shortAnswer("请简述为什么浮点数会出现精度问题。", "浮点数由符号位、指数和尾数组成，尾数位数有限，许多十进制小数转换成二进制后是无限展开，只能截断或舍入保存，因此会在存储和运算中产生精度误差。", "分析重点是“二进制展开无法有限表示”和“尾数位数有限”。")
                        )
                ),
                new ChapterSpec(
                        "存储系统",
                        "主存、Cache 与局部性原理",
                        List.of(
                                statement("Cache 的设计依据之一是程序访问具有局部性。", "时间局部性和空间局部性解释了为什么小而快的缓存能提升性能。"),
                                statement("主存、Cache 和外存共同构成了层次化存储系统。", "不同层次在速度、容量和成本之间进行平衡。"),
                                statement("命中 Cache 时，处理器通常不必直接访问更慢的主存。", "这正是 Cache 提升平均访问速度的核心机制。"),
                                statement("写策略不同会影响 Cache 与主存数据一致性维护方式。", "写直达、写回等策略各有开销和适用场景。")
                        ),
                        List.of(
                                statement("Cache 的容量越大，命中率一定 100%，因此只需无限增大 Cache。", "命中率不会无限逼近 100%，且容量、成本和时延之间需要平衡。"),
                                statement("局部性原理只适用于数据访问，不适用于指令访问。", "程序指令执行同样具有明显局部性。"),
                                statement("Cache 与主存之间不存在映射关系，只是简单复制全部内容。", "Cache 以块为单位与主存建立映射，不会完整复制主存。"),
                                statement("只要有 Cache，主存访问时间就不再重要。", "缺失时仍然需要访问主存，主存性能仍然会影响系统。")
                        ),
                        List.of(
                                fill("程序在短时间内反复访问同一数据，体现的是 ____ 局部性。", List.of("时间"), "时间局部性指刚访问过的信息在不久后很可能再次被访问。"),
                                fill("Cache 与主存之间通常以 ____ 为单位进行数据交换。", List.of("块"), "块是 Cache 与主存传送和映射的基本单位。"),
                                fill("为了提高平均访问速度，计算机采用 ____ 化存储结构。", List.of("层次"), "层次化存储通过多层介质平衡速度、容量和成本。")
                        ),
                        List.of(
                                shortAnswer("请说明局部性原理与 Cache 命中率之间的关系。", "局部性越强，刚访问过的数据或邻近数据越可能再次被访问，Cache 把这些内容保存在更快的存储层中，就更容易发生命中。因此局部性原理是 Cache 能有效工作的理论基础。", "要把“时间/空间局部性”和“提高命中率”直接关联起来。"),
                                shortAnswer("请简述为什么存储系统要采用层次结构。", "高速存储器速度快但容量小、成本高，低速存储器容量大但速度慢。通过构建寄存器、Cache、主存、外存的层次结构，可以在总体成本可接受的前提下尽量接近高速存储的访问体验。", "答题时应写出“速度、容量、成本”三者之间的折中。")
                        )
                ),
                new ChapterSpec(
                        "指令系统与CPU",
                        "寻址方式、流水线与处理器执行",
                        List.of(
                                statement("寻址方式决定了指令如何获得操作数。", "立即数、直接、间接、寄存器等方式都在解决操作数来源问题。"),
                                statement("流水线技术的目标之一是提高指令吞吐率。", "它通过让多条指令分阶段重叠执行提升效率。"),
                                statement("程序计数器通常用于存放下一条将要执行指令的地址。", "PC 的更新是指令顺序执行和转移控制的重要基础。"),
                                statement("控制器负责协调指令执行过程中的时序和控制信号。", "控制器与运算器共同完成处理器主要功能。")
                        ),
                        List.of(
                                statement("采用流水线后，每条指令的执行延迟一定变短。", "流水线主要提升吞吐率，不一定降低单条指令时延。"),
                                statement("立即寻址方式需要再访问内存才能得到操作数。", "立即数通常直接编码在指令中。"),
                                statement("程序计数器保存的是当前程序的全部机器指令。", "PC 只保存当前或下一条指令地址，不存放整段程序内容。"),
                                statement("控制器只负责加减乘除等算术运算。", "算术逻辑运算主要由运算器或 ALU 完成。")
                        ),
                        List.of(
                                fill("用于保存下一条指令地址的寄存器通常称为 ____。", List.of("程序计数器", "PC"), "程序计数器 PC 用于控制指令顺序执行。"),
                                fill("把一条指令的执行分成若干阶段并重叠处理的技术称为 ____。", List.of("流水线"), "流水线通过阶段重叠提高处理器吞吐率。"),
                                fill("指令中操作数直接写在指令字段里的寻址方式称为 ____ 寻址。", List.of("立即"), "立即寻址不必再根据地址去访存取操作数。")
                        ),
                        List.of(
                                shortAnswer("请说明流水线为什么能提高吞吐率。", "流水线把取指、译码、执行等阶段拆开，让不同指令在同一时刻处于不同阶段并行推进。这样虽然单条指令仍要经过多个阶段，但单位时间内完成的指令数增加，因此整体吞吐率提高。", "解析要区分“吞吐率提升”和“单条指令延迟变化”不是一回事。"),
                                shortAnswer("请简述立即寻址和寄存器寻址的差别。", "立即寻址的操作数直接写在指令中，优点是取数快、无需额外访存，但常受位数限制；寄存器寻址的操作数放在寄存器里，需要先指定寄存器编号，适合频繁参与运算的数据。", "答题可从“操作数存放位置”和“访问代价”两个方面比较。")
                        )
                )
        ));
    }

    private static SubjectSpec computerNetwork() {
        return new SubjectSpec("计算机网络", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "网络体系结构",
                        "分层思想与常见协议角色",
                        List.of(
                                statement("分层体系结构有助于降低网络设计与实现的复杂度。", "把问题拆分到不同层处理，有利于协议独立演进和接口清晰。"),
                                statement("应用层协议通常直接面向用户应用需求。", "HTTP、DNS、SMTP 等都属于应用层协议。"),
                                statement("TCP/IP 模型中的不同层次各自承担不同功能。", "例如网络层负责寻址与转发，传输层负责端到端通信。"),
                                statement("协议分层后，相邻层之间通过接口协作。", "每层向上提供服务、向下使用服务是分层思想的重要体现。")
                        ),
                        List.of(
                                statement("网络分层的意义在于让每一层都直接处理所有网络问题。", "分层恰恰是为了职责分离，而不是让每层包办一切。"),
                                statement("只要分层设计合理，不同层协议之间就不需要任何接口。", "层间接口是分层协作的基础。"),
                                statement("应用层一定只包含浏览器相关协议，其他应用都不属于应用层。", "应用层协议远不止浏览器访问相关内容。"),
                                statement("分层越多，性能一定越高，因此层数应该无限增加。", "层次过多会带来额外开销，设计需要权衡。")
                        ),
                        List.of(
                                fill("HTTP、DNS 等常见协议通常被归类在 ____ 层。", List.of("应用"), "这些协议直接服务于具体网络应用需求。"),
                                fill("网络体系结构中，把复杂问题拆成若干职责层次的思想称为 ____。", List.of("分层"), "分层思想是计算机网络设计的基础。"),
                                fill("在分层模型中，一层通常向其 ____ 层提供服务。", List.of("上"), "下层实现功能后，向上层提供可调用的服务接口。")
                        ),
                        List.of(
                                shortAnswer("请说明计算机网络为什么采用分层结构。", "采用分层结构可以把复杂网络通信问题拆分为若干相对独立的子问题，使协议设计、实现、测试和维护更清晰；同时也便于不同厂商按照统一接口进行互操作。", "分析要覆盖“降低复杂度”和“便于互操作”两个价值。"),
                                shortAnswer("请简述服务、接口和协议三者的关系。", "协议是同层实体之间通信时遵守的规则；服务是一层向上一层提供的功能；接口则是相邻两层之间交互的边界。协议规定同层如何说话，接口规定上下层怎么配合，服务体现最终能做什么。", "回答时要区分“同层规则”和“相邻层调用边界”。")
                        )
                ),
                new ChapterSpec(
                        "IP与路由",
                        "IP 地址、子网划分与转发",
                        List.of(
                                statement("IP 地址用于在网络层标识主机或接口。", "这是网络层实现寻址和转发的基础。"),
                                statement("子网掩码可用于判断目标地址与本机是否处于同一子网。", "主机通过掩码与地址按位与，判断网络前缀是否一致。"),
                                statement("路由器根据路由表决定数据包下一跳。", "转发决策依赖网络层转发表或路由表。"),
                                statement("默认网关通常用于把发往其他网络的数据交给路由器转发。", "当目标不在本地子网时，主机会把数据交给默认网关。")
                        ),
                        List.of(
                                statement("IP 地址只在应用层中才有意义，路由器并不关心它。", "路由器就是根据网络层地址进行转发。"),
                                statement("只要两台主机的 IP 地址前几位相同，它们就一定在同一子网。", "是否同网段还要结合子网掩码判断。"),
                                statement("子网掩码的作用是给数据加密，防止地址泄露。", "子网掩码用于划分网络号和主机号，不负责加密。"),
                                statement("默认网关必须与目标服务器的 IP 地址完全相同。", "默认网关是本地子网内的路由器地址。")
                        ),
                        List.of(
                                fill("判断两个主机是否位于同一子网时，通常需要结合 IP 地址与 ____。", List.of("子网掩码"), "同一子网判断依赖网络前缀是否一致。"),
                                fill("当目标地址不在本地网段时，主机通常把数据交给 ____ 转发。", List.of("默认网关", "网关"), "默认网关通常是本地路由器在该网段上的接口。"),
                                fill("网络层中负责跨网络转发分组的典型设备是 ____。", List.of("路由器"), "路由器基于路由表进行下一跳选择。")
                        ),
                        List.of(
                                shortAnswer("请说明子网掩码在 IP 编址中的作用。", "子网掩码用于区分 IP 地址中的网络前缀和主机部分。主机或路由器可通过地址与掩码按位与判断网络归属，从而决定是直接交付还是通过网关转发。", "答题关键是说清“划分网络号/主机号”和“辅助转发判断”。"),
                                shortAnswer("请简述默认网关的作用。", "默认网关是主机通往其他网络的出口。当目标地址不在本地子网中时，主机会把分组发送给默认网关，由它继续选择路由并转发。没有默认网关，本机通常只能与本地网段通信。", "不要把默认网关理解为“目标主机”，它是本地路由出口。")
                        )
                ),
                new ChapterSpec(
                        "TCP与应用层",
                        "可靠传输、端口与典型应用协议",
                        List.of(
                                statement("TCP 提供面向连接的可靠传输服务。", "建立连接、确认、重传、流量控制等机制共同支持可靠传输。"),
                                statement("UDP 不保证可靠交付，但开销较小。", "它没有连接建立和复杂确认机制，适合对实时性更敏感的场景。"),
                                statement("端口号用于区分同一主机上的不同应用进程。", "IP 定位主机，端口进一步定位主机上的具体应用。"),
                                statement("DNS 的作用是把域名解析为 IP 地址等相关记录。", "这使得用户可以通过易记的域名访问网络服务。")
                        ),
                        List.of(
                                statement("TCP 和 UDP 的差别仅在于端口号长度不同。", "二者在连接方式、可靠性、控制机制等方面都不同。"),
                                statement("UDP 因为没有确认机制，所以一定不能传输音视频数据。", "实时音视频恰恰经常利用 UDP 降低时延。"),
                                statement("端口号是用来唯一标识全网每一台主机的。", "主机标识依靠 IP，端口标识的是主机内的应用。"),
                                statement("DNS 解析成功后，域名和 IP 之间就永远不会变化。", "DNS 记录可以更新，缓存也会过期。")
                        ),
                        List.of(
                                fill("用于标识同一主机上不同应用进程的编号称为 ____。", List.of("端口号", "端口"), "IP 负责主机定位，端口号负责进程定位。"),
                                fill("TCP 建立连接时经典的过程通常称为 ____。", List.of("三次握手"), "三次握手用于同步双方初始序号并确认通信能力。"),
                                fill("把域名转换为 IP 地址等记录的系统称为 ____。", List.of("DNS"), "DNS 是互联网中的分布式命名系统。")
                        ),
                        List.of(
                                shortAnswer("请比较 TCP 与 UDP 的主要区别。", "TCP 面向连接，提供可靠传输、顺序交付、流量控制和拥塞控制，适合对正确性要求高的场景；UDP 无连接、开销小、时延低，但不保证可靠性和顺序，适合实时语音视频、简单查询等场景。", "不要只写“一个可靠一个不可靠”，还应结合时延、开销和适用场景分析。"),
                                shortAnswer("请说明为什么端口号是网络通信中必要的。", "一台主机上通常同时运行多个网络应用，仅靠 IP 地址只能找到主机，无法区分具体应用进程。端口号把到达主机的数据进一步分发到对应服务，如浏览器请求发往 Web 服务，邮件数据发往邮件服务。", "关键是说明“IP 找主机，端口找进程”。")
                        )
                )
        ));
    }

    private static SubjectSpec dataStructure() {
        return new SubjectSpec("数据结构", TARGET_COUNT_PER_SUBJECT, List.of(
                new ChapterSpec(
                        "线性表与栈队列",
                        "顺序结构、链式结构及栈队列特性",
                        List.of(
                                statement("栈是一种后进先出的线性结构。", "后进先出是栈最本质的访问特点。"),
                                statement("队列通常遵循先进先出的访问规则。", "先入队的元素通常先出队。"),
                                statement("顺序表支持按下标随机访问元素。", "连续存储结构使其随机访问效率较高。"),
                                statement("链表插入和删除某个已知结点附近元素通常较灵活。", "只需调整指针链接，不必整体搬移大量元素。")
                        ),
                        List.of(
                                statement("栈和队列的访问顺序完全相同，只是名称不同。", "二者一个是 LIFO，一个是 FIFO，语义不同。"),
                                statement("链表中的每个结点必须在内存中连续存放。", "链表结点逻辑相连即可，物理地址可以离散。"),
                                statement("顺序表在任意位置插入元素都一定比链表快。", "中间插入往往需要整体移动元素。"),
                                statement("队列只能在同一端同时完成入队和出队。", "典型队列是队尾入队、队头出队。")
                        ),
                        List.of(
                                fill("只允许在一端进行插入和删除操作的线性结构称为 ____。", List.of("栈"), "栈的典型特征是只在栈顶进行操作。"),
                                fill("先进先出的线性结构通常称为 ____。", List.of("队列"), "队列强调先进入的数据先离开。"),
                                fill("链表通过结点中的 ____ 信息把离散元素连接起来。", List.of("指针", "引用"), "链表不要求物理连续，依赖链接字段组织逻辑顺序。")
                        ),
                        List.of(
                                shortAnswer("请比较顺序表与链表的优缺点。", "顺序表连续存储，随机访问快、空间局部性好，但中间插入删除通常需要移动元素；链表插入删除更灵活，不要求连续存储，但随机访问慢、额外需要指针域。具体选择应结合操作特点与内存约束。", "答题时要同时分析“访问效率”和“插删代价”。"),
                                shortAnswer("请说明为什么函数调用通常可以用栈来支持。", "函数调用具有明显的“后调用先返回”特征，符合栈的后进先出规律。每次调用时把返回地址、局部变量等信息压入栈中，函数结束时再按相反顺序弹出恢复现场，因此栈非常适合管理调用过程。", "核心是把“调用/返回顺序”与“后进先出”联系起来。")
                        )
                ),
                new ChapterSpec(
                        "树与二叉树",
                        "树结构、遍历与二叉树性质",
                        List.of(
                                statement("二叉树中每个结点最多只有两个孩子。", "这是二叉树区别于一般树的基本定义。"),
                                statement("树的先序遍历是先访问根结点，再访问子树。", "对于二叉树通常是根、左、右的顺序。"),
                                statement("满二叉树中每一层结点数都达到最大值。", "满二叉树是结构最紧凑的一类二叉树。"),
                                statement("二叉搜索树的中序遍历结果是有序的。", "左子树小于根、右子树大于根的性质决定了这一点。")
                        ),
                        List.of(
                                statement("二叉树中每个结点一定恰好有两个孩子。", "“最多两个”不等于“必须两个”。"),
                                statement("树的叶子结点一定拥有一个或多个孩子。", "叶子结点恰好是没有孩子的结点。"),
                                statement("中序遍历任何二叉树的结果一定都是升序。", "只有二叉搜索树才具有这一性质。"),
                                statement("树结构天然支持按下标 O(1) 访问任意结点。", "树更擅长层次表示，不具备顺序表式随机访问能力。")
                        ),
                        List.of(
                                fill("二叉树先序遍历的典型顺序是根、____、右。", List.of("左"), "先序遍历访问次序通常是根结点、左子树、右子树。"),
                                fill("没有孩子的结点通常称为 ____ 结点。", List.of("叶子", "叶"), "叶子结点是树中最末端的结点。"),
                                fill("在二叉搜索树中，对结点执行 ____ 遍历通常能得到有序序列。", List.of("中序"), "中序遍历会按键值从小到大输出。")
                        ),
                        List.of(
                                shortAnswer("请说明二叉搜索树为什么便于查找。", "二叉搜索树满足左子树关键字小于根、右子树关键字大于根的有序性，因此查找时每比较一次都能排除一半方向的子树，平均情况下效率较高。", "分析重点是利用有序性缩小搜索范围，而不是简单说“像数组一样好找”。"),
                                shortAnswer("请简述先序、中序、后序遍历的区别。", "三者区别在于访问根结点的时机不同：先序是根左右，中序是左根右，后序是左右根。不同遍历顺序适用于不同问题，例如表达式树求值常用后序，二叉搜索树有序输出常用中序。", "回答时最好同时给出用途示例。")
                        )
                ),
                new ChapterSpec(
                        "图与排序查找",
                        "图遍历、最短路径与排序查找基础",
                        List.of(
                                statement("广度优先搜索通常借助队列实现。", "BFS 需要按照“先发现先扩展”的顺序推进。"),
                                statement("深度优先搜索常通过递归或栈实现。", "DFS 强调沿一条路径尽可能深入。"),
                                statement("二分查找要求查找表有序。", "没有有序性就无法通过中间元素排除一半区间。"),
                                statement("快速排序的核心思想之一是通过划分把序列分成左右两部分。", "划分后再递归处理子区间是快速排序的基本流程。")
                        ),
                        List.of(
                                statement("二分查找适用于任意无序序列，只要数据量足够大就能高效工作。", "无序序列无法依据中间元素比较结果缩小一半范围。"),
                                statement("广度优先搜索一定比深度优先搜索访问结点更少。", "访问结点数量取决于图结构与问题目标，并无绝对结论。"),
                                statement("快速排序一定是稳定排序。", "经典快速排序通常不是稳定排序。"),
                                statement("图中两个顶点有边相连，就一定不存在其他路径连接它们。", "直接边与其他可能路径并不冲突。")
                        ),
                        List.of(
                                fill("在有序数组中查找目标值，经典的对数级查找方法是 ____ 查找。", List.of("二分"), "二分查找利用有序性不断缩小查找区间。"),
                                fill("广度优先搜索通常使用 ____ 这种先进先出的结构维护待访问结点。", List.of("队列"), "BFS 的层次推进天然对应队列。"),
                                fill("在图算法中，表示“从源点到其余顶点最短路径”的经典单源算法之一是 ____ 算法。", List.of("Dijkstra", "迪杰斯特拉"), "当边权非负时，Dijkstra 是常见选择。")
                        ),
                        List.of(
                                shortAnswer("请说明为什么二分查找要求序列有序。", "二分查找每次比较中间元素后，都要根据大小关系直接舍弃左半或右半区间。只有当序列有序时，这种“舍弃一半”的推理才成立；若序列无序，比较结果无法说明另一半中是否还有目标值。", "要点是解释“为什么能排除一半”，而不仅仅记结论。"),
                                shortAnswer("请比较 BFS 与 DFS 的特点。", "BFS 按层次逐步扩展，适合求无权图最短路径或分层问题，通常使用队列；DFS 沿路径尽量深入，适合拓扑、连通性、回溯等问题，常用递归或栈实现。二者访问顺序、辅助结构和典型应用场景都不同。", "答题应从“访问策略”“辅助结构”“应用场景”三个方面比较。")
                        )
                )
        ));
    }

    private static StatementSeed statement(String text, String reason) {
        return new StatementSeed(text, reason);
    }

    private static FillSeed fill(String prompt, List<String> answers, String analysis) {
        return new FillSeed(prompt, answers, analysis);
    }

    private static ShortSeed shortAnswer(String prompt, String referenceAnswer, String analysis) {
        return new ShortSeed(prompt, referenceAnswer, analysis);
    }

    record QuestionSeed(
            String stem,
            String type,
            String subject,
            String chapter,
            String difficulty,
            BigDecimal score,
            String analysis,
            String answerJson,
            List<OptionSeed> options
    ) {
    }

    record OptionSeed(String label, String content, boolean correct) {
    }

    record OptionMaterial(String text, boolean correct, String reason) {
    }

    record SubjectSpec(String subject, int targetCount, List<ChapterSpec> chapters) {
    }

    record ChapterSpec(
            String name,
            String focus,
            List<StatementSeed> truths,
            List<StatementSeed> myths,
            List<FillSeed> fills,
            List<ShortSeed> shorts
    ) {
    }

    record StatementSeed(String text, String reason) {
    }

    record FillSeed(String prompt, List<String> answers, String analysis) {
    }

    record ShortSeed(String prompt, String referenceAnswer, String analysis) {
    }
}
