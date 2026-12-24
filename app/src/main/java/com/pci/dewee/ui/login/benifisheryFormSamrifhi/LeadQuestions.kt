package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import java.time.LocalDate
import java.time.Period

/**
 * Direct translation of sheet "1. Lead (baseline)".
 * Question ids == "Qn No." column. "Flow/Logic" column == visibleIf.
 *
 * Options of questions listed in LeadMasters.BY_QID come from the login master tables (mstSMD*);
 * the hardcoded options below are only the FALLBACK when a master is empty.
 */
object LeadQuestions {

    private val YES_NO = listOf("Yes", "No")
    private val MONTHS = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val LOAN_SOURCES = listOf(
        "Public sector bank", "Gramin bank", "Cooperative bank", "Private bank",
        "SHG or CLF", "MFI -NBFC"
    )

    private fun yn(id: String, text: String, required: Boolean = true, visibleIf: (Answers) -> Boolean = { true }) =
        Question(id, text, QType.YES_NO, YES_NO, required = required, visibleIf = visibleIf)

    /** Master ke label me case/space ka farak ho to bhi flow chale. */
    private fun Answers.isAny(id: String, vararg labels: String): Boolean =
        labels.any { it.equals(this[id]?.trim(), ignoreCase = true) }

    fun build(lookup: LookupData): List<Section> =
        listOf(sectionA(lookup), sectionB(), sectionC()).map { s ->
            s.copy(questions = s.questions.map { bindMaster(it, lookup) })
        }

    /**
     * Master-bound question: options are read lazily from the master table on every call
     * (so they are fresh after preloadMasters). Empty master -> previous provider / hardcoded options.
     */
    private fun bindMaster(q: Question, lookup: LookupData): Question {
        val key = LeadMasters.BY_QID[q.id] ?: return q
        val prev = q.optionsProvider
        return q.copy(optionsProvider = { a ->
            lookup.masterOptions(key).ifEmpty { prev?.invoke(a) ?: q.options }
        })
    }

    // ───────────────────────── Section A ─────────────────────────
    private fun sectionA(lookup: LookupData) = Section(
        "Section A — Beneficiary and enterprise details (Qn 2–54)",
        listOf(
            Question("2", "State", QType.AUTO),
            Question("3", "District", QType.DROPDOWN, optionsProvider = { lookup.districts() }),
            Question("4", "Aspirational District", QType.AUTO),
            Question("5", "Block", QType.DROPDOWN, optionsProvider = { lookup.blocks(it["3"]) }),
            Question(
                "6",
                "Gram Panchayat",
                QType.DROPDOWN,
                optionsProvider = { lookup.gramPanchayats(it["3"], it["5"]) }),
            Question("7", "Village", QType.TEXT),
            Question(
                "8", "Address", QType.AUTO, hint = "Auto-filled from GPS",
                validate = { a -> if (a[LAT_KEY].isNullOrBlank() || a[LNG_KEY].isNullOrBlank()) "Location not captured – tap Refresh location" else null }),
            Question(
                "9", "Pincode", QType.AUTO, hint = "Auto-filled from GPS", manualIfEmpty = true,
                validate = { a -> if (!Regex("\\d{6}").matches(a["9"].orEmpty())) "Pincode must be 6 digits" else null }),
            Question("10", "Name of the owner", QType.TEXT),
            Question("11", "Gender", QType.SINGLE, listOf("Female", "Male", "Other")),
            Question("12", "Date of birth", QType.DATE, validate = { a ->
                a["12"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }?.let {
                    if (Period.between(
                            it,
                            LocalDate.now()
                        ).years < 18
                    ) "Owner must be 18 years or older" else null
                }
            }),
            Question("13", "Mobile number", QType.PHONE),
            Question("13.a", "Alternate Number", QType.PHONE, required = false),
            Question("14", "Name of guardian / parent", QType.TEXT),
            Question(
                "15", "Highest education level completed", QType.DROPDOWN,
                // Options API master mstSMDEducation se (bindMaster). Niche wahi list hai, sirf master khali hone par.
                options = listOf(
                    "No formal education", "Primary (1-5)", "Upper primary (6-8)", "Secondary (9-10)",
                    "Higher secondary (11-12)", "Graduate & above", "Vocational-diploma"
                )
            ),
            Question(
                "16",
                "Community",
                QType.SINGLE,
                listOf("Hindu", "Muslim", "Other", "Prefer not to say")
            ),
            Question(
                "17",
                "Caste category",
                QType.SINGLE,
                // mst_Caste jaisa hi (Caste_Id 1..5). Master mile to options wahin se (LeadMasters.BY_QID)
                listOf("SC", "ST", "OBC", "General", "Prefer not to say")
            ),
            yn("18", "Is the owner a person with disability?"),

            yn("19", "Are you currently a member of an SHG?"),
            Question(
                "20",
                "Name of SHG member (as registered)",
                QType.TEXT,
                visibleIf = { it.isYes("19") }),
            Question("21", "Name of SHG", QType.TEXT, visibleIf = { it.isYes("19") }),
            Question("22", "Year of joining the SHG", QType.YEAR, visibleIf = { it.isYes("19") }),
            Question("23", "Name of VO", QType.TEXT, visibleIf = { it.isYes("19") }),
            Question("24", "Name of CLF", QType.TEXT, visibleIf = { it.isYes("19") }),

            Question("25", "Name of enterprise", QType.TEXT),
            Question(
                "26",
                "Type of enterprise",
                QType.DROPDOWN,
                optionsProvider = { lookup.enterpriseTypes() }),
            Question("27", "Enterprise category", QType.AUTO),
            // Note: sheet has no Qn 28 (numbering jumps 27 -> 29)
            Question(
                "29", "Remarks (if enterprise category is Others)", QType.TEXT,
                visibleIf = { it["27"].equals("Others", ignoreCase = true) }),
            Question(
                "30", "Category of business installation", QType.SINGLE,
                listOf("Agricultural", "Commercial", "Residential")
            ),

            yn("31", "Do you have a grid connection?"),
            Question(
                "32",
                "What is the electricity usage for your enterprise last month (Units)",
                QType.DECIMAL,
                min = 0.0,
                visibleIf = { it.isYes("31") }),
            Question(
                "33", "Electricity bill for last month (Rs)", QType.DECIMAL,
                min = 0.0, visibleIf = { it.isYes("31") }),

            yn("34", "Do you use a DG (diesel generator) set?"),
            Question(
                "35", "Average daily hours of DG operation", QType.DECIMAL, hint = "Hours",
                min = 0.0, max = 24.0, visibleIf = { it.isYes("34") }),
            Question(
                "36", "Capacity of DG set", QType.DECIMAL, hint = "HP",
                min = 0.0, visibleIf = { it.isYes("34") }),
            Question(
                "37", "Average diesel expense in a Month", QType.DECIMAL, hint = "₹",
                min = 0.0, visibleIf = { it.isYes("34") }),

            yn("38", "Do you use any motor appliances?"),
            Question(
                "39", "If yes, mention the machine/ equipment that contains the motor", QType.TEXT,
                visibleIf = { it.isYes("38") }),
            Question(
                "40", "What is the capacity of the motor (hp)", QType.DECIMAL,
                min = 0.0, visibleIf = { it.isYes("38") }),
            Question(
                "41", "How many hours a week the machine wasn't working when needed", QType.INTEGER,
                min = 1.0, max = 24.0, visibleIf = { it.isYes("38") }),

            Question("42", "In which year did you start this business?", QType.YEAR),
            Question(
                "43", "How many days a week does the enterprise usually operate?", QType.INTEGER,
                min = 0.0, max = 7.0
            ),
            Question(
                "44", "How many hours a day does the enterprise usually operate?", QType.DECIMAL,
                min = 0.0, max = 24.0
            ),
            Question(
                "45", "No of units processed/produced or sales in an hour", QType.NUMBER_OR_CHOICE,
                extraChoices = listOf("Not Applicable"), min = 0.0
            ),
            Question(
                "46",
                "What is the current waste generation in your enterprise",
                QType.NUMBER_OR_CHOICE,
                hint = "Quantity (kg)",
                extraChoices = listOf("Not Applicable"),
                min = 0.0
            ),
            Question(
                "47",
                "What is the average monthly revenue (sales) of the enterprise in a normal month?",
                QType.DECIMAL,
                hint = "₹, estimate",
                min = 0.0
            ),
            Question(
                "48",
                "What is the average monthly expenditure of the enterprise (stock, rent, power, wages etc.)?",
                QType.DECIMAL,
                hint = "₹, estimate",
                min = 0.0
            ),
            Question(
                "49", "In a normal year, how many months are your sales much lower than usual?",
                QType.INTEGER, min = 0.0, max = 12.0
            ),
            Question(
                "50", "Which months are slowest?", QType.MULTI, MONTHS,
                visibleIf = { (it.int("49") ?: 0) > 0 },
                // Qn 49 me jitne mahine likhe, utne hi chunne hain (2 likha to koi bhi 2 mahine)
                validate = { a ->
                    val n = a.int("49") ?: 0
                    val picked = a.multi("50").size
                    when {
                        n <= 0 || picked == 0 -> null
                        picked != n -> "Select exactly $n month${if (n > 1) "s" else ""} (as per Qn 49)"
                        else -> null
                    }
                }),
            Question(
                "51",
                "In a slow month, what are your sales (₹)?",
                QType.DECIMAL,
                hint = "₹, estimate",
                min = 0.0,
                visibleIf = { (it.int("49") ?: 0) > 0 }),
            Question(
                "52",
                "In your best month, what are your sales (₹)?",
                QType.DECIMAL,
                hint = "₹, estimate",
                min = 0.0
            ),
            Question(
                "53",
                "How many paid workers (other than you) work in the enterprise?",
                QType.INTEGER,
                min = 0.0
            ),
            Question(
                "54", "Of the paid workers, how many are women?", QType.INTEGER, min = 0.0,
                validate = { a ->
                    val w = a.int("54")
                    val t = a.int("53")
                    if (w != null && t != null && w > t) "Cannot be more than paid workers (Qn 53)" else null
                }),
        )
    )

    // ───────────────────────── Section B ─────────────────────────
    private fun sectionB(): Section {
        val hasLoan: (Answers) -> Boolean = { it.isYes("59") }
        val wantsExpansion: (Answers) -> Boolean = {
            it.isAny("72", "Yes") || it.isAny("74", "Yes", "Maybe")
        }
        val loanSelected: (Answers) -> Boolean = {
            wantsExpansion(it) && it.multi("78").any { x -> x.trim().equals("Loan", ignoreCase = true) }
        }
        val sourcePlus = LOAN_SOURCES

        return Section(
            "Section B — Existing credit profile and behaviour (Qn 55–85)",
            listOf(
                yn("55", "Do you have a bank account in your own name?"),
                Question(
                    "56",
                    "Which of these identity documents do you have?",
                    QType.MULTI,
                    listOf("PAN Card", "Aadhaar Card", "Bank Account", "Voter ID", "Ration card", "None"),
                    exclusive = setOf("None")
                ),
                Question(
                    "57", "Do you know if your PAN and Aadhaar are linked?", QType.SINGLE,
                    listOf("Yes, linked", "No, not linked", "Do not know"),
                    // Master labels "Aadhaar Card" / "PAN Card" hain, form ke "Aadhaar" / "PAN":
                    // dono me chalne ke liye startsWith
                    visibleIf = {
                        val d = it.multi("56")
                        d.any { x -> x.startsWith("Aadhaar", ignoreCase = true) } &&
                                d.any { x -> x.startsWith("PAN", ignoreCase = true) }
                    }),
                yn(
                    "58",
                    "Have you ever taken a business loan from a bank, MFI or NBFC (including loans already closed)?"
                ),
                yn("59", "Do you currently have any outstanding loan (business or non-business)?"),

                Question(
                    "60",
                    "Number of currently active loans",
                    QType.INTEGER,
                    min = 1.0,
                    visibleIf = hasLoan
                ),
                Question(
                    "61", "Source of this loan", QType.SINGLE,
                    sourcePlus + listOf(
                        "Moneylender",
                        "Relatives or friends",
                        "Other (please specify)"
                    ),
                    visibleIf = hasLoan
                ),
                Question(
                    "62", "Main purpose of this loan", QType.SINGLE,
                    listOf(
                        "DRE or solar",
                        "Business expansion",
                        "Agriculture",
                        "House",
                        "Education",
                        "Medical",
                        "Personal expenses",
                        "Debt repayment",
                        "Other (please specify)"
                    ),
                    visibleIf = hasLoan
                ),
                Question(
                    "63",
                    "Original loan amount",
                    QType.DECIMAL,
                    hint = "₹, estimate",
                    min = 0.0,
                    visibleIf = hasLoan
                ),
                Question(
                    "64",
                    "Outstanding balance",
                    QType.DECIMAL,
                    hint = "₹, estimate",
                    min = 0.0,
                    visibleIf = hasLoan
                ),
                Question(
                    "65",
                    "Loan Tenure",
                    QType.INTEGER,
                    hint = "Months (unit not given in sheet – confirm)",
                    min = 1.0,
                    visibleIf = hasLoan
                ),
                Question(
                    "66",
                    "EMI / instalment amount",
                    QType.DECIMAL,
                    hint = "₹",
                    min = 0.0,
                    visibleIf = hasLoan
                ),
                Question(
                    "67",
                    "EMI Frequency",
                    QType.SINGLE,
                    listOf("Monthly", "Quarterly"),
                    visibleIf = hasLoan
                ),
                Question(
                    "68",
                    "Interest rate (if known)",
                    QType.NUMBER_OR_CHOICE,
                    hint = "% per year",
                    extraChoices = listOf("Interest-free (0%)", "Don't know"),
                    min = 0.0,
                    visibleIf = hasLoan
                ),
                Question(
                    "69", "Was there any month in which EMI was missed", QType.SINGLE,
                    listOf("No", "Yes, under 30 days", "Yes, over 30 days"), visibleIf = hasLoan
                ),

                yn("70", "Have you ever had a loan application rejected?"),
                Question(
                    "71", "Reason given for rejection", QType.MULTI,
                    listOf(
                        "No collateral",
                        "No credit history",
                        "Bad credit history",
                        "Insufficient income proof",
                        "Poor business operations",
                        "Missing documents",
                        "No guarantor",
                        "Not told a reason",
                        "Other (please specify)"
                    ),
                    visibleIf = { it.isYes("70") }),

                Question(
                    "72", "Do you plan to expand or diversify your business in the next 1–2 years?",
                    QType.SINGLE, listOf("Yes", "No", "Not sure")
                ),
                Question(
                    "73", "What are the main reasons for not planning to expand?", QType.MULTI,
                    listOf(
                        "Access to affordable finance",
                        "Complex loan paperwork",
                        "Lack of awareness of schemes",
                        "Mobility constraints to visit bank",
                        "Perceived market risk",
                        "No Udyam or other registration",
                        "Other (please specify)"
                    ),
                    visibleIf = { it.isAny("72", "No", "Not sure") }),
                Question(
                    "74",
                    "If credit support and guidance you need were available, would you consider expanding?",
                    QType.SINGLE,
                    listOf("Yes", "No", "Maybe"),
                    visibleIf = { it.isAny("72", "No", "Not sure") }),

                Question(
                    "75", "What type of expansion is planned?", QType.SINGLE,
                    listOf(
                        "Raw material or stock",
                        "Machinery, equipment",
                        "Solar or DRE",
                        "Renovate or expand shop",
                        "New premises",
                        "Vehicle or transport",
                        "Other (please specify)"
                    ),
                    visibleIf = wantsExpansion
                ),
                Question(
                    "76",
                    "Please describe how you plan to expand",
                    QType.LONG_TEXT,
                    hint = "Max 50 words",
                    maxWords = 50,
                    visibleIf = wantsExpansion
                ),
                Question(
                    "77", "Estimated capital required for the planned expansion", QType.DECIMAL,
                    hint = "₹, estimate", min = 0.0, visibleIf = wantsExpansion
                ),
                Question(
                    "78", "How do you plan to finance this expansion?", QType.MULTI,
                    listOf("Own savings", "Loan", "Subsidy or grant", "Informal borrowing"),
                    visibleIf = wantsExpansion
                ),

                Question(
                    "79",
                    "Loan amount required",
                    QType.DECIMAL,
                    hint = "₹",
                    min = 0.0,
                    visibleIf = loanSelected
                ),
                Question(
                    "80",
                    "What is the highest monthly instalment you could pay comfortably, even in a slow month (₹)?",
                    QType.DECIMAL,
                    hint = "₹",
                    min = 0.0,
                    visibleIf = loanSelected
                ),
                Question(
                    "81", "For how long would you like the loan?", QType.SINGLE,
                    listOf(
                        "6 months", "12 months", "18 months", "24 months", "36 months",
                        "More than 36 months", "Don't know"
                    ),
                    visibleIf = loanSelected
                ),
                Question(
                    "82", "Would you want a break from instalments at the start?", QType.SINGLE,
                    listOf("Yes, 1 month", "Yes, 2–3 months", "No need", "Don't know"),
                    visibleIf = loanSelected
                ),
                Question(
                    "83", "What could you offer as security for loan?", QType.MULTI,
                    listOf(
                        "Nothing",
                        "SHG group guarantee",
                        "Family guarantor",
                        "Land or house",
                        "Gold",
                        "Business equipment",
                        "Other (specify)"
                    ),
                    exclusive = setOf("Nothing"), visibleIf = loanSelected
                ),
                Question(
                    "84",
                    "Upto what interest rate would you be willing to pay for the loan?",
                    QType.DROPDOWN,
                    hint = "% per year (sheet says \"8 and higher\"; capped at 36 here)",
                    options = (8..36).map { it.toString() },
                    visibleIf = loanSelected
                ),
                Question(
                    "85", "Which source would you prefer for this loan?", QType.SINGLE,
                    LOAN_SOURCES + "Other (please specify)", visibleIf = loanSelected
                ),
            )
        )
    }

    // ───────────────────────── Section C ─────────────────────────
    private fun sectionC(): Section {
        val yesNotAware = listOf("Yes", "Not aware")
        return Section(
            "Section C — Financial literacy and business practices (Qn 86–106)",
            listOf(
                Question(
                    "86",
                    "Which of these business loans or schemes have you heard of?",
                    QType.MULTI,
                    listOf(
                        "Mudra Loan", "PMEGP", "SHG or CLF bank loan", "Kisan Credit Card",
                        "Bank working-capital loan (CC/OD)", "MFI or NBFC loan", "None"
                    ),
                    exclusive = setOf("None")
                ),
                Question(
                    "87", "Which of these financial products have you heard of?", QType.MULTI,
                    listOf(
                        "Savings account", "Fixed or recurring deposit", "Insurance",
                        "Pension scheme (e.g. APY)", "Credit card", "UPI", "None"
                    ),
                    exclusive = setOf("None")
                ),
                yn("88", "Are you aware of your CIBIL score?"),
                Question(
                    "89", "Specify your CIBIL score", QType.INTEGER, required = false,
                    min = 300.0, max = 900.0, visibleIf = { it.isYes("88") }),
                Question(
                    "90", "Before taking a loan, what would you check?", QType.MULTI,
                    listOf(
                        "Interest rate",
                        "Collateral",
                        "Repayment capacity",
                        "Total amount to repay incl. charges",
                        "Loan tenure",
                        "Penalty for late payment",
                        "None of the above"
                    ),
                    exclusive = setOf("None of the above")
                ),
                Question(
                    "91",
                    "Do you know how to work out your break-even ?",
                    QType.YES_NO,
                    yesNotAware
                ),
                Question(
                    "92",
                    "Do you know how to plan your cash flow ?",
                    QType.YES_NO,
                    yesNotAware
                ),
                Question(
                    "93", "Do you know how to manage stock (inventory) — how much to buy and when?",
                    QType.YES_NO, yesNotAware
                ),
                yn(
                    "94",
                    "Do you regularily keep a register (digital also works) for recording your business sales and expenses?"
                ),
                Question(
                    "95", "(Field worker) If she keeps a register, did you see it?", QType.SINGLE,
                    listOf("Seen", "Not seen"), visibleIf = { it.isYes("94") }),
                Question(
                    "96",
                    "In the last 3 months, did you ever run short of money to buy stock or pay a business expense on time?",
                    QType.SINGLE,
                    listOf("Never", "Once or twice", "Often")
                ),
                Question(
                    "97",
                    "In the last 3 months, what did you do for customer acquisition and retention",
                    QType.MULTI,
                    listOf(
                        "Word of mouth",
                        "Signboard or display",
                        "WhatsApp or social media",
                        "Home delivery",
                        "Credit to regular customers",
                        "Discounts or offers",
                        "New product to attract customers",
                        "Nothing specific"
                    ),
                    hint = "Don't read aloud",
                    exclusive = setOf("Nothing specific")
                ),
                yn("98", "Do you have a separate bank account for your business transactions?"),
                Question(
                    "99", "How are the enterprise's transactions usually made?", QType.SINGLE,
                    listOf("Mostly cash", "Mostly UPI or bank", "Mixed")
                ),
                yn("100", "Is the enterprise registered under Udyam (MSME registration)?"),
                Question(
                    "101", "Why have you not registered under Udyam?", QType.SINGLE,
                    listOf(
                        "Lack of awareness",
                        "Don't know the process",
                        "Worried about tax or scrutiny",
                        "No benefit seen",
                        "Missing documents",
                        "Other (please specify)"
                    ),
                    visibleIf = { it["100"] == "No" }),
                Question(
                    "102", "Would you like to register under Udyam in the future?", QType.SINGLE,
                    listOf("Yes", "No", "Not sure"), visibleIf = { it["100"] == "No" }),
                Question(
                    "103", "Have you ever filed an Income Tax Return (ITR)?", QType.SINGLE,
                    listOf(
                        "Yes, for the last financial year", "Yes, but not for the last year",
                        "Never filed", "Don't know"
                    )
                ),
                Question(
                    "104", "Who decides how the income from your business is spent?", QType.SINGLE,
                    listOf("Myself", "Jointly with family", "Spouse or another family member")
                ),
                yn("105", "In the last 6 months, have you visited a bank or lender on your own?"),
                Question("106", "Image of the enterprise", QType.IMAGE),
            )
        )
    }
}