package com.example.core

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AcademicAmber
import com.example.ui.theme.AcademicCrimson
import com.example.ui.theme.AcademicEmerald
import com.example.ui.theme.AcademicPlum
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.NavyContainer

data class SubjectItem(
    val id: String,
    val nameEn: String,
    val nameUr: String,
    val nameAr: String,
    val topics: List<String>,
    val accent: Color
) {
    fun localizedName(lang: AppLanguage): String = when (lang) {
        AppLanguage.EN -> nameEn
        AppLanguage.UR -> nameUr
        AppLanguage.AR -> nameAr
    }
}

data class MathFormula(
    val category: String,
    val title: String,
    val formula: String,
    val note: String
)

object CurriculumData {
    val educationBoards = listOf(
        "Sindh Board",
        "Karachi Board (BSEK)",
        "Punjab Boards",
        "Federal Board (FBISE)",
        "KPK Boards",
        "Balochistan Board",
        "Cambridge O-Level",
        "Cambridge A-Level"
    )

    val academicGroups = listOf(
        "General",
        "Science",
        "Computer Science",
        "Pre-Engineering",
        "Pre-Medical",
        "Commerce / Humanities"
    )

    val countries = listOf(
        "Pakistan",
        "Saudi Arabia",
        "UAE",
        "Qatar",
        "United Kingdom",
        "International"
    )

    val classes: List<Int> = (1..12).toList()

    val mathTopics = listOf(
        "Addition & Subtraction",
        "Multiplication & Division",
        "Fractions & Decimals",
        "Percentages & Ratios",
        "Algebra & Equations",
        "Quadratic Equations",
        "Geometry",
        "Mensuration",
        "Trigonometry",
        "Statistics",
        "Probability",
        "Word Problems",
        "Graphs & Coordinates"
    )

    val writingTypes = listOf(
        "Sick Leave Application",
        "Fee Concession Application",
        "Principal Application",
        "Leave Application",
        "English Letter",
        "Urdu Letter",
        "Arabic Letter",
        "Essay",
        "Paragraph",
        "Story",
        "Speech",
        "School Notice",
        "Permission Letter"
    )

    val qaTypes = listOf(
        "MCQs",
        "Short Questions",
        "Long Questions",
        "Important Exam Questions",
        "Chapter-wise Questions",
        "Revision Worksheet"
    )

    val homeworkTypes = listOf(
        "Daily Homework",
        "Textbook Exercise",
        "Workbook Question",
        "Fill in the Blanks",
        "True / False",
        "Matching Questions",
        "Short & Long Answers",
        "Complete Worksheet"
    )

    val noteModes = listOf(
        "Short Revision Notes",
        "Detailed Chapter Notes",
        "Lesson Summary",
        "Important Definitions",
        "Key Bullet Points",
        "Exam Questions from PDF"
    )

    val subjects = listOf(
        SubjectItem(
            id = "math",
            nameEn = "Mathematics",
            nameUr = "ریاضی",
            nameAr = "الرياضيات",
            topics = listOf("Quadratic Equations", "Linear Graphs", "Trigonometric Ratios", "Fractions & Ratios", "Circle Geometry"),
            accent = NavyContainer
        ),
        SubjectItem(
            id = "english",
            nameEn = "English",
            nameUr = "انگلش",
            nameAr = "اللغة الإنجليزية",
            topics = listOf("Tenses", "Active & Passive Voice", "Direct & Indirect Speech", "Essay Writing", "Comprehension"),
            accent = AcademicSky
        ),
        SubjectItem(
            id = "urdu",
            nameEn = "Urdu",
            nameUr = "اردو",
            nameAr = "اللغة الأردية",
            topics = listOf("اردو قواعد (Grammar)", "مضمون نویسی", "درخواست و خطوط", "تشریح اشعار", "تلخیص نگاری"),
            accent = AcademicEmerald
        ),
        SubjectItem(
            id = "physics",
            nameEn = "Physics",
            nameUr = "طبیعیات (Physics)",
            nameAr = "الفيزياء",
            topics = listOf("Newton's Laws of Motion", "Ohm's Law Numericals", "Work, Energy & Power", "Optics & Reflection", "Kinematics"),
            accent = AcademicPlum
        ),
        SubjectItem(
            id = "chemistry",
            nameEn = "Chemistry",
            nameUr = "کیمیا (Chemistry)",
            nameAr = "الكيمياء",
            topics = listOf("Balancing Equations", "Mole Concept Numericals", "Periodic Table Trends", "Acids, Bases & Salts", "Chemical Bonding"),
            accent = AcademicAmber
        ),
        SubjectItem(
            id = "biology",
            nameEn = "Biology",
            nameUr = "حیاتیات (Biology)",
            nameAr = "الأحياء",
            topics = listOf("Cell Structure", "Human Digestive System", "Photosynthesis", "Genetics Basics", "Classification of Organisms"),
            accent = AcademicEmerald
        ),
        SubjectItem(
            id = "cs",
            nameEn = "Computer Science",
            nameUr = "کمپیوٹر سائنس",
            nameAr = "علوم الحاسوب",
            topics = listOf("Algorithms & Flowcharts", "Hardware & Software", "Binary & Number Systems", "Programming Basics", "Computer Networks"),
            accent = AcademicSky
        ),
        SubjectItem(
            id = "islamiat",
            nameEn = "Islamiat",
            nameUr = "اسلامیات",
            nameAr = "التربية الإسلامية",
            topics = listOf("Pillars of Islam", "Seerat-un-Nabi (PBUH)", "Selected Verses & Hadith", "Islamic Ethics", "Short & Long Qs"),
            accent = AcademicEmerald
        ),
        SubjectItem(
            id = "pak_studies",
            nameEn = "Pakistan Studies",
            nameUr = "مطالعہ پاکستان",
            nameAr = "دراسات باكستان",
            topics = listOf("Ideology of Pakistan", "Constitution Highlights", "Geography & Climate", "Economy & Agriculture", "Historical Timeline"),
            accent = NavyContainer
        ),
        SubjectItem(
            id = "arabic",
            nameEn = "Arabic",
            nameUr = "عربی",
            nameAr = "اللغة العربية",
            topics = listOf("النحو (Grammar)", "الصرف (Morphology)", "القراءة والفهم", "Vocabulary & Verbs", "Translation Exercises"),
            accent = AcademicAmber
        ),
        SubjectItem(
            id = "social",
            nameEn = "Social Studies & Geography",
            nameUr = "سماجی علوم و جغرافیہ",
            nameAr = "الدراسات الاجتماعية",
            topics = listOf("World Maps & Continents", "History Epochs", "Environmental Studies", "Civics & Citizenship", "Natural Resources"),
            accent = AcademicCrimson
        ),
        SubjectItem(
            id = "gen_science",
            nameEn = "General Science",
            nameUr = "جنرل سائنس",
            nameAr = "العلوم العامة",
            topics = listOf("States of Matter", "Solar System", "Plants & Ecosystems", "Electricity Basics", "Human Senses"),
            accent = AcademicPlum
        )
    )

    val formulaLibrary = listOf(
        MathFormula("Algebra", "Quadratic Formula", "x = (-b ± √(b² - 4ac)) / 2a", "For ax² + bx + c = 0, a ≠ 0"),
        MathFormula("Algebra", "Square of Sum", "(a + b)² = a² + 2ab + b²", "Fundamental binomial identity"),
        MathFormula("Algebra", "Square of Difference", "(a - b)² = a² - 2ab + b²", "Fundamental binomial identity"),
        MathFormula("Algebra", "Difference of Squares", "a² - b² = (a + b)(a - b)", "Fast factoring identity"),
        MathFormula("Algebra", "Cube of Sum", "(a + b)³ = a³ + 3a²b + 3ab² + b³", "Useful for Class 9–10 algebra"),
        MathFormula("Geometry", "Area of Triangle", "A = ½ × base × height", "Also Heron's formula for 3 sides"),
        MathFormula("Geometry", "Pythagoras Theorem", "a² + b² = c²", "Right-angled triangle, c = hypotenuse"),
        MathFormula("Geometry", "Circle Area", "A = πr²", "r = radius, π ≈ 3.1416"),
        MathFormula("Geometry", "Circumference", "C = 2πr", "Perimeter around a circle"),
        MathFormula("Mensuration", "Volume of Cylinder", "V = πr²h", "r = radius, h = height"),
        MathFormula("Mensuration", "Volume of Sphere", "V = (4/3)πr³", "Surface area S = 4πr²"),
        MathFormula("Mensuration", "Cuboid Volume", "V = l × w × h", "Surface area = 2(lw + lh + wh)"),
        MathFormula("Trigonometry", "SOH-CAH-TOA", "sin θ = P/H, cos θ = B/H, tan θ = P/B", "Right triangle trigonometric ratios"),
        MathFormula("Trigonometry", "Pythagorean Identity", "sin²θ + cos²θ = 1", "Core trig identity"),
        MathFormula("Coordinate", "Distance Formula", "d = √((x₂ - x₁)² + (y₂ - y₁)²)", "Distance between two points"),
        MathFormula("Coordinate", "Slope of Line", "m = (y₂ - y₁) / (x₂ - x₁)", "Line equation: y = mx + c"),
        MathFormula("Percentage", "Percentage", "% = (Part / Whole) × 100", "Profit % = (Profit / Cost) × 100"),
        MathFormula("Statistics", "Arithmetic Mean", "x̄ = Σx / n", "Sum of observations divided by count"),
        MathFormula("Probability", "Basic Probability", "P(E) = Favorable / Total", "Always 0 ≤ P(E) ≤ 1")
    )

    const val OWNER_ADMIN_EMAIL = "sameerhijazi0315@gmail.com"
}
