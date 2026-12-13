package com.example.data.catalog

data class SubjectSuggestion(
    val name: String,
    val examTag: String,
    val colorHex: String,
    val starterChapters: List<String> = emptyList()
)

object EducationCatalog {

    val educationLevels = listOf(
        "Primary School",
        "Middle School",
        "Secondary School",
        "Senior Secondary",
        "College",
        "University",
        "Competitive Exam Preparation",
        "Other"
    )

    val schoolClassesByLevel = mapOf(
        "Primary School" to listOf("Class 1", "Class 2", "Class 3", "Class 4", "Class 5"),
        "Middle School" to listOf("Class 6", "Class 7", "Class 8"),
        "Secondary School" to listOf("Class 9", "Class 10"),
        "Senior Secondary" to listOf("Class 11", "Class 12")
    )

    val higherEdCourses = listOf(
        "Diploma",
        "Undergraduate",
        "Postgraduate",
        "Other Professional Course"
    )

    val popularDegrees = listOf(
        "B.Tech / B.E. Computer Science",
        "B.Tech / B.E. Electronics & Mechanical",
        "B.Sc. Science",
        "B.Com. Commerce",
        "B.A. Humanities",
        "MBBS / Medical",
        "LL.B. / Law",
        "BBA / MBA",
        "BCA / MCA",
        "Other Degree"
    )

    val semesters = listOf(
        "Semester 1", "Semester 2", "Semester 3", "Semester 4",
        "Semester 5", "Semester 6", "Semester 7", "Semester 8",
        "Year 1", "Year 2", "Year 3", "Year 4"
    )

    val boards = listOf(
        "CBSE",
        "ICSE",
        "CISCE",
        "UP Board",
        "Bihar Board",
        "Rajasthan Board",
        "MP Board",
        "Maharashtra Board",
        "Other State Boards",
        "Other"
    )

    val streams = listOf(
        "Science PCM",
        "Science PCB",
        "Science PCMB",
        "Commerce",
        "Arts / Humanities",
        "Other"
    )

    val competitiveExams = listOf(
        "JEE Main",
        "JEE Advanced",
        "NEET UG",
        "CUET",
        "UPSC",
        "State PCS",
        "SSC CGL",
        "SSC CHSL",
        "Railway Exams",
        "Banking Exams",
        "NDA",
        "CDS",
        "AFCAT",
        "State Police",
        "Defence Exams",
        "CTET",
        "UPTET",
        "GATE",
        "CAT",
        "CLAT",
        "Other"
    )

    val studySchedules = listOf(
        "Early Bird (5 AM – 9 AM)",
        "Morning & Afternoon",
        "After School (4 PM – 9 PM)",
        "Night Owl (9 PM – 1 AM)",
        "Flexible Schedule"
    )

    val studyModes = listOf(
        "Self Study",
        "Online Lecture",
        "Offline Lecture",
        "Practice",
        "Revision",
        "Homework",
        "Mock Test",
        "Reading",
        "Other"
    )

    val taskTypes = listOf(
        "Homework",
        "Assignment",
        "Revision",
        "Practice Questions",
        "Mock Test",
        "School Work",
        "College Work",
        "Exam Preparation"
    )

    val slotTypes = listOf(
        "STUDY" to "Study Block",
        "EXAM_PREP" to "Exam Prep",
        "HOMEWORK" to "Homework",
        "BREAK" to "Break",
        "SLEEP" to "Sleep",
        "OTHER" to "Other"
    )

    val noteTypes = listOf(
        "PERSONAL" to "Personal",
        "FORMULA" to "Formulas",
        "REVISION" to "Revision",
        "IMPORTANT_Q" to "Important Qs"
    )

    val subjectColorPalette = listOf(
        "#70F05D",
        "#32C878",
        "#FF812F",
        "#4DA6FF",
        "#B57BFF",
        "#FFD166",
        "#FF6B8B",
        "#2EC4B6"
    )

    fun isSchoolLevel(level: String): Boolean =
        level in listOf("Primary School", "Middle School", "Secondary School", "Senior Secondary")

    fun isHigherEdLevel(level: String): Boolean =
        level in listOf("College", "University")

    fun isPrimaryMode(level: String): Boolean = level == "Primary School"

    fun suggestSubjects(
        educationLevel: String,
        classOrCourse: String,
        board: String,
        stream: String,
        degreeCourse: String,
        targetExams: List<String>
    ): List<SubjectSuggestion> {
        val result = LinkedHashMap<String, SubjectSuggestion>()
        var colorIdx = 0
        fun nextColor(): String {
            val c = subjectColorPalette[colorIdx % subjectColorPalette.size]
            colorIdx++
            return c
        }

        val schoolTag = when {
            isSchoolLevel(educationLevel) && board.isNotBlank() && board != "Other" -> "$board $classOrCourse"
            isSchoolLevel(educationLevel) && classOrCourse.isNotBlank() -> classOrCourse
            isHigherEdLevel(educationLevel) && degreeCourse.isNotBlank() -> degreeCourse
            else -> educationLevel
        }

        // 1. Academic level / class / course subjects
        val baseSubjects: List<Pair<String, List<String>>> = when {
            educationLevel == "Primary School" || classOrCourse in listOf("Class 1", "Class 2", "Class 3", "Class 4", "Class 5") -> listOf(
                "Mathematics" to listOf("Numbers & Counting", "Addition & Subtraction", "Shapes & Patterns", "Measurements"),
                "English" to listOf("Reading Comprehension", "Grammar Basics", "Vocabulary & Spelling", "Story Writing"),
                "Hindi" to listOf("वर्णमाला और मात्राएँ", "पाठ अभ्यास", "व्याकरण परिचय", "कहानी लेखन"),
                "Environmental Studies" to listOf("My Family & Neighborhood", "Plants & Animals", "Water & Air", "Our Earth"),
                "General Knowledge" to listOf("Countries & Capitals", "Nature & Science Facts", "Sports & Culture")
            )

            educationLevel == "Middle School" || classOrCourse in listOf("Class 6", "Class 7", "Class 8") -> listOf(
                "Mathematics" to listOf("Integers & Fractions", "Algebraic Expressions", "Geometry & Mensuration", "Data Handling"),
                "Science" to listOf("Nutrition & Living Organisms", "Motion & Force", "Light & Electricity", "Acids, Bases & Salts"),
                "Social Science" to listOf("Ancient & Medieval History", "Our Environment (Geography)", "Civics & Democracy"),
                "English" to listOf("Prose & Poetry", "Grammar & Tenses", "Essay & Letter Writing"),
                "Hindi" to listOf("गद्य और पद्य", "व्याकरण", "रचनात्मक लेखन"),
                "Sanskrit" to listOf("शब्द रूप एवं धातु रूप", "पाठ अभ्यास", "अनुवाद"),
                "Computer" to listOf("Computer Fundamentals", "Spreadsheets & Docs", "Intro to Coding")
            )

            educationLevel == "Secondary School" || classOrCourse in listOf("Class 9", "Class 10") -> listOf(
                "Mathematics" to listOf("Real Numbers & Polynomials", "Linear & Quadratic Equations", "Triangles & Trigonometry", "Statistics & Probability"),
                "Science" to listOf("Chemical Reactions & Metals", "Life Processes & Heredity", "Light & Human Eye", "Electricity & Magnetism"),
                "Social Science" to listOf("Nationalism & Modern World", "Resources & Agriculture", "Power Sharing & Federalism", "Development & Economy"),
                "English" to listOf("Literature Reader", "Integrated Grammar", "Analytical Writing"),
                "Hindi" to listOf("काव्य खंड", "गद्य खंड", "व्याकरण एवं लेखन"),
                "Sanskrit" to listOf("अपठित अवबोधनम्", "संधि एवं समास", "पाठ अभ्यास"),
                "Computer Applications" to listOf("Networking & Internet", "HTML & Cyber Ethics", "Python / Programming Basics")
            )

            educationLevel == "Senior Secondary" || classOrCourse in listOf("Class 11", "Class 12") -> when (stream) {
                "Science PCM" -> listOf(
                    "Physics" to listOf("Kinematics & Laws of Motion", "Electrostatics & Current", "Optics & Modern Physics"),
                    "Chemistry" to listOf("Atomic Structure & Bonding", "Thermodynamics & Equilibrium", "Organic Chemistry Fundamentals"),
                    "Mathematics" to listOf("Sets, Relations & Functions", "Calculus (Limits to Integrals)", "Vectors, 3D & Probability"),
                    "English" to listOf("Reading & Comprehension", "Literature", "Advanced Writing Skills"),
                    "Computer Science" to listOf("Python Programming", "Data Structures", "SQL & Database Concepts"),
                    "Physical Education" to listOf("Sports Physiology", "Yoga & Lifestyle", "Training in Sports")
                )
                "Science PCB" -> listOf(
                    "Physics" to listOf("Mechanics & Properties of Matter", "Electrostatics & Optics", "Modern Physics"),
                    "Chemistry" to listOf("Physical Chemistry", "Inorganic Chemistry", "Organic Chemistry"),
                    "Biology" to listOf("Cell Structure & Genetics", "Human Physiology", "Biotechnology & Ecology"),
                    "English" to listOf("Reading & Comprehension", "Literature", "Writing Skills"),
                    "Physical Education" to listOf("Anatomy & Fitness", "Yoga & Nutrition")
                )
                "Science PCMB" -> listOf(
                    "Physics" to listOf("Mechanics", "Electromagnetism", "Modern Physics"),
                    "Chemistry" to listOf("Physical Chemistry", "Inorganic Chemistry", "Organic Chemistry"),
                    "Mathematics" to listOf("Algebra & Trigonometry", "Calculus", "Vectors & Probability"),
                    "Biology" to listOf("Genetics & Evolution", "Human Physiology", "Ecology"),
                    "English" to listOf("Literature & Writing")
                )
                "Commerce" -> listOf(
                    "Accountancy" to listOf("Accounting Principles", "Partnership Accounts", "Company Accounts & Financial Analysis"),
                    "Business Studies" to listOf("Management Principles", "Business Finance", "Marketing Management"),
                    "Economics" to listOf("Microeconomics", "Macroeconomics", "Indian Economic Development"),
                    "Mathematics" to listOf("Matrices & Determinants", "Calculus & Financial Math", "Statistics"),
                    "English" to listOf("Literature & Business Writing"),
                    "Entrepreneurship" to listOf("Opportunity Sensing", "Enterprise Planning", "Resource Mobilization")
                )
                "Arts / Humanities" -> listOf(
                    "History" to listOf("Ancient Civilizations", "Medieval Society", "Modern World & Indian History"),
                    "Geography" to listOf("Physical Geography", "Human Geography", "India: People & Economy"),
                    "Political Science" to listOf("Indian Constitution", "Political Theory", "Contemporary World Politics"),
                    "Sociology" to listOf("Social Institutions", "Indian Society", "Social Change"),
                    "Psychology" to listOf("Cognitive Processes", "Self & Personality", "Psychological Disorders"),
                    "Economics" to listOf("Microeconomics", "Macroeconomics"),
                    "English" to listOf("Literature & Essay Writing"),
                    "Hindi" to listOf("साहित्य एवं रचना")
                )
                else -> listOf(
                    "English" to listOf("Core Reading & Writing"),
                    "Mathematics" to listOf("Core Mathematics"),
                    "General Studies" to listOf("Core Concepts")
                )
            }

            isHigherEdLevel(educationLevel) -> when {
                degreeCourse.contains("Computer", ignoreCase = true) || degreeCourse.contains("BCA", ignoreCase = true) -> listOf(
                    "Data Structures & Algorithms" to listOf("Arrays & Linked Lists", "Trees & Graphs", "Dynamic Programming"),
                    "Operating Systems" to listOf("Processes & Threads", "Memory Management", "File Systems"),
                    "Database Management" to listOf("ER Modeling & SQL", "Normalization", "Transactions & Indexing"),
                    "Computer Networks" to listOf("OSI & TCP/IP Model", "Routing & Transport Layer", "Application Protocols"),
                    "Software Engineering" to listOf("SDLC & Agile", "Architecture & Testing")
                )
                degreeCourse.contains("Commerce", ignoreCase = true) || degreeCourse.contains("MBA", ignoreCase = true) -> listOf(
                    "Financial Accounting" to listOf("Financial Statements", "Ratio Analysis", "Cost Accounting"),
                    "Corporate Finance" to listOf("Time Value of Money", "Capital Budgeting", "Risk & Return"),
                    "Business Law" to listOf("Contract Act", "Company Law"),
                    "Marketing Strategy" to listOf("Consumer Behavior", "Digital & Brand Strategy")
                )
                degreeCourse.contains("Medical", ignoreCase = true) -> listOf(
                    "Anatomy" to listOf("General Anatomy", "Neuroanatomy"),
                    "Physiology" to listOf("Cardiovascular & Respiratory", "Endocrine System"),
                    "Biochemistry" to listOf("Enzymes & Metabolism", "Molecular Biology")
                )
                degreeCourse.contains("Law", ignoreCase = true) -> listOf(
                    "Constitutional Law" to listOf("Fundamental Rights", "Directive Principles & Federalism"),
                    "Law of Contracts" to listOf("Offer & Acceptance", "Breach & Remedies"),
                    "Criminal Law" to listOf("General Exceptions", "Offences & Procedure")
                )
                else -> listOf(
                    "Core Subject 1" to listOf("Unit 1: Foundations", "Unit 2: Applications"),
                    "Core Subject 2" to listOf("Unit 1: Theory", "Unit 2: Case Studies"),
                    "Elective / Lab" to listOf("Practical Module 1")
                )
            }

            else -> emptyList()
        }

        baseSubjects.forEach { (name, chapters) ->
            result[name.lowercase()] = SubjectSuggestion(
                name = name,
                examTag = schoolTag,
                colorHex = nextColor(),
                starterChapters = chapters
            )
        }

        // 2. Competitive exam subjects
        targetExams.forEach { exam ->
            subjectsForExam(exam).forEach { (name, chapters) ->
                val key = "${name.lowercase()}|${exam.lowercase()}"
                if (!result.containsKey(name.lowercase())) {
                    result[name.lowercase()] = SubjectSuggestion(
                        name = name,
                        examTag = exam,
                        colorHex = nextColor(),
                        starterChapters = chapters
                    )
                } else if (!result.containsKey(key) && educationLevel == "Competitive Exam Preparation") {
                    result[key] = SubjectSuggestion(
                        name = name,
                        examTag = exam,
                        colorHex = nextColor(),
                        starterChapters = chapters
                    )
                }
            }
        }

        if (result.isEmpty()) {
            listOf("General Studies", "Mathematics", "English").forEach { name ->
                result[name.lowercase()] = SubjectSuggestion(
                    name = name,
                    examTag = educationLevel,
                    colorHex = nextColor(),
                    starterChapters = listOf("Chapter 1: Fundamentals", "Chapter 2: Practice Set")
                )
            }
        }

        return result.values.toList()
    }

    fun subjectsForExam(examName: String): List<Pair<String, List<String>>> = when {
        examName.contains("JEE", ignoreCase = true) -> listOf(
            "Physics" to listOf("Mechanics & Rotational Motion", "Electrostatics & Magnetism", "Optics & Modern Physics"),
            "Chemistry" to listOf("Physical Chemistry", "Organic Reaction Mechanisms", "Inorganic Coordination & Blocks"),
            "Mathematics" to listOf("Calculus", "Coordinate Geometry", "Algebra & Vectors")
        )
        examName.contains("NEET", ignoreCase = true) -> listOf(
            "Physics" to listOf("Mechanics & Thermodynamics", "Electricity & Optics", "Modern Physics"),
            "Chemistry" to listOf("Physical Chemistry", "Organic Chemistry", "Inorganic Chemistry"),
            "Biology" to listOf("Diversity & Cell Biology", "Human & Plant Physiology", "Genetics, Biotech & Ecology")
        )
        examName.contains("UPSC", ignoreCase = true) || examName.contains("PCS", ignoreCase = true) -> listOf(
            "History" to listOf("Ancient & Medieval India", "Modern Indian History", "Art & Culture"),
            "Geography" to listOf("Physical Geography", "Indian Geography", "World Resources"),
            "Polity" to listOf("Indian Constitution", "Parliament & Judiciary", "Governance"),
            "Economy" to listOf("Macroeconomics & Budget", "Banking & Monetary Policy", "Sustainable Development"),
            "Environment" to listOf("Ecology & Biodiversity", "Climate Change & Treaties"),
            "Science & Tech" to listOf("Space & Defence Tech", "Biotechnology & IT"),
            "Current Affairs" to listOf("National Affairs", "International Relations")
        )
        examName.contains("SSC", ignoreCase = true) || examName.contains("Railway", ignoreCase = true) || examName.contains("Police", ignoreCase = true) -> listOf(
            "Quantitative Aptitude" to listOf("Arithmetic & Percentages", "Algebra & Geometry", "Data Interpretation"),
            "Reasoning" to listOf("Verbal & Non-Verbal Reasoning", "Puzzles & Coding-Decoding"),
            "English" to listOf("Grammar & Error Spotting", "Vocabulary & Comprehension"),
            "General Awareness" to listOf("Static GK & Polity", "History, Science & Current Affairs")
        )
        examName.contains("Banking", ignoreCase = true) -> listOf(
            "Quantitative Aptitude" to listOf("Simplification & Number Series", "Data Interpretation", "Arithmetic"),
            "Reasoning" to listOf("Seating Arrangement & Puzzles", "Syllogism & Inequalities"),
            "English" to listOf("Reading Comprehension", "Cloze Test & Para Jumbles"),
            "Banking Awareness" to listOf("RBI & Monetary Policy", "Financial Markets & Current Affairs")
        )
        examName.contains("NDA", ignoreCase = true) || examName.contains("CDS", ignoreCase = true) || examName.contains("AFCAT", ignoreCase = true) || examName.contains("Defence", ignoreCase = true) -> listOf(
            "Mathematics" to listOf("Algebra & Trigonometry", "Calculus & Matrices", "Statistics"),
            "English" to listOf("Comprehension & Grammar", "Vocabulary"),
            "General Ability" to listOf("Physics & Chemistry", "History, Geography & Defence GK")
        )
        examName.contains("CTET", ignoreCase = true) || examName.contains("UPTET", ignoreCase = true) -> listOf(
            "Child Development & Pedagogy" to listOf("Learning Theories", "Inclusive Education"),
            "Language I & II" to listOf("Comprehension & Pedagogy"),
            "Mathematics & EVS" to listOf("Content & Pedagogical Issues")
        )
        examName.contains("GATE", ignoreCase = true) -> listOf(
            "Engineering Mathematics" to listOf("Linear Algebra & Calculus", "Probability & Discrete Math"),
            "Core Domain Subjects" to listOf("Core Module 1", "Core Module 2", "Core Module 3"),
            "General Aptitude" to listOf("Verbal Ability", "Numerical Ability")
        )
        examName.contains("CAT", ignoreCase = true) -> listOf(
            "VARC" to listOf("Reading Comprehension", "Para Summaries & Odd One Out"),
            "DILR" to listOf("Logical Reasoning Sets", "Data Interpretation Charts"),
            "Quantitative Ability" to listOf("Arithmetic", "Algebra & Number System", "Geometry")
        )
        examName.contains("CLAT", ignoreCase = true) -> listOf(
            "Legal Reasoning" to listOf("Constitutional & Contract Passages", "Torts & Criminal Law"),
            "English Language" to listOf("Reading Passages & Inference"),
            "Current Affairs & GK" to listOf("National & Legal Developments"),
            "Logical & Quantitative Techniques" to listOf("Critical Reasoning", "Data Sets")
        )
        examName.contains("CUET", ignoreCase = true) -> listOf(
            "Language Test" to listOf("Reading Comprehension & Verbal Ability"),
            "Domain Subjects" to listOf("Core Domain Syllabus"),
            "General Test" to listOf("General Knowledge & Quantitative Reasoning")
        )
        else -> listOf(
            "Core Paper 1" to listOf("Unit 1: Fundamentals", "Unit 2: Practice"),
            "Core Paper 2" to listOf("Unit 1: Applied Topics", "Unit 2: Revision")
        )
    }

    fun motivationalQuotes(language: String, isPrimary: Boolean): List<String> = when {
        language == "hi" && isPrimary -> listOf(
            "हर दिन थोड़ा-थोड़ा पढ़कर तुम सुपरस्टार बन सकते हो!",
            "शाबाश! तुम्हारी मेहनत तुम्हें और होशियार बना रही है।",
            "छोटे कदम भी बड़ी जीत दिलाते हैं — चलो आज का लक्ष्य पूरा करें!"
        )
        language == "hi" -> listOf(
            "निरंतरता ही सफलता की सबसे बड़ी कुंजी है। आज का लक्ष्य पूरा करें!",
            "हर एक केंद्रित घंटा आपको आपके सपने के और करीब ले जाता है।",
            "स्मार्ट रिवीजन और नियमित अभ्यास से हर परीक्षा जीती जा सकती है।"
        )
        isPrimary -> listOf(
            "Every small study session makes your brain stronger! Keep shining!",
            "Great job showing up today! Let's complete today's fun learning goal!",
            "Step by step, page by page — you are doing amazing!"
        )
        else -> listOf(
            "Small daily focus sessions compound into extraordinary exam results.",
            "Consistency beats intensity — lock in today's study target.",
            "Master one topic deeply today, and tomorrow feels lighter."
        )
    }
}

object AppLabels {
    fun t(lang: String, en: String, hi: String): String = if (lang == "hi") hi else en
}
