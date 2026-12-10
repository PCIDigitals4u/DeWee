package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.pci.dewee.ui.login.TblBeneficiary
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Tab "3. After 6 months"  (Qn 1–36).
 * [lead] = the beneficiary's Lead record ("asked if answered No previously", "Lead Qn 38 = Yes").
 * [post] = its Post-expansion record (Section G only when Post-expansion Qn 13 = "Approved").
 */
object AfterSixMonthsQuestions {

    private val YES_NOT_AWARE = listOf("Yes", "Not aware")

    fun build(lead: TblBeneficiary, post: TblPostExpansion?): List<Section> {
        val disbursed = post?.ApplicationStatus == "Approved"
        val g: (Answers) -> Boolean = { disbursed }

        return listOf(
            Section(
                "Section G — Loan use and repayment (Qn 1–6)",
                listOf(
                    Question(
                        "1",
                        "Number of instalments due so far",
                        QType.INTEGER,
                        hint = "Auto-calculated – field worker confirms",
                        min = 0.0,
                        visibleIf = g
                    ),
                    Question(
                        "2",
                        "Number of instalments paid",
                        QType.INTEGER,
                        min = 0.0,
                        visibleIf = g
                    ),
                    Question(
                        "3",
                        "Number of instalments missed or not yet paid",
                        QType.INTEGER,
                        min = 0.0,
                        visibleIf = g
                    ),
                    Question(
                        "4", "How was repayment verified?", QType.SINGLE,
                        listOf("Passbook", "Lender statement", "Self-reported only"), visibleIf = g
                    ),
                    Question(
                        "5",
                        "If any instalment was missed, what was the main reason?",
                        QType.SINGLE,
                        listOf(
                            "Low sales / seasonal dip", "Household emergency", "Illness in family",
                            "Instalment too high", "Paying another loan", "Lender did not collect",
                            "Other (please specify)"
                        ),
                        visibleIf = { disbursed && (it.int("3") ?: 0) > 0 }),
                    Question(
                        "6",
                        "Outstanding amount on this loan",
                        QType.DECIMAL,
                        hint = "₹, estimate (auto-calculated)",
                        min = 0.0,
                        visibleIf = g
                    ),
                )
            ),
            Section(
                "Section I — Subsidy (Qn 7–10)",
                listOf(
                    Question(
                        "7",
                        "Have you received any subsidy for your investment or expansion?",
                        QType.SINGLE,
                        listOf("Yes", "No", "Applied, not yet received")
                    ),
                    Question(
                        "8",
                        "Name of subsidy scheme",
                        QType.TEXT,
                        visibleIf = { it["7"] == "Yes" }),
                    Question(
                        "9",
                        "Subsidy amount received",
                        QType.DECIMAL,
                        hint = "₹",
                        min = 0.0,
                        visibleIf = { it["7"] == "Yes" }),
                    Question(
                        "10",
                        "Date subsidy was credited",
                        QType.DATE,
                        visibleIf = { it["7"] == "Yes" }),
                )
            ),
            Section(
                "Section H — Revenue, income and growth (Qn 11–22)",
                listOf(
                    Question(
                        "11",
                        "How many days a week does the enterprise usually operate?",
                        QType.INTEGER,
                        min = 0.0,
                        max = 7.0
                    ),
                    Question(
                        "12",
                        "How many hours a day does the enterprise usually operate?",
                        QType.DECIMAL,
                        min = 0.0,
                        max = 24.0
                    ),
                    Question(
                        "13",
                        "No of units processed/produced or sales in an hour",
                        QType.NUMBER_OR_CHOICE,
                        extraChoices = listOf("Not Applicable"),
                        min = 0.0
                    ),
                    Question(
                        "14",
                        "What is the average monthly revenue (sales) of the enterprise in a normal month?",
                        QType.DECIMAL,
                        hint = "₹, estimate",
                        min = 0.0
                    ),
                    Question(
                        "15",
                        "What is the average monthly expenditure of the enterprise (stock, rent, power, wages etc.)?",
                        QType.DECIMAL,
                        hint = "₹, estimate",
                        min = 0.0
                    ),
                    Question(
                        "16", "Compared with 6 months ago, your monthly sales are:", QType.SINGLE,
                        listOf(
                            "Much higher (more than 25%)",
                            "Somewhat higher (10–25%)",
                            "About the same",
                            "Somewhat lower",
                            "Much lower",
                            "Don't know"
                        )
                    ),
                    Question(
                        "17",
                        "In a slow month, what are your sales (₹)?",
                        QType.DECIMAL,
                        hint = "₹, estimate",
                        min = 0.0
                    ),
                    Question(
                        "18",
                        "In your best month, what are your sales (₹)?",
                        QType.DECIMAL,
                        hint = "₹, estimate",
                        min = 0.0
                    ),
                    Question(
                        "19",
                        "How many paid workers (other than you) work in the enterprise?",
                        QType.INTEGER,
                        min = 0.0
                    ),
                    Question(
                        "20", "Of the paid workers, how many are women?", QType.INTEGER, min = 0.0,
                        visibleIf = { (it.int("19") ?: 0) > 0 },
                        validate = { a ->
                            val w = a.int("20");
                            val t = a.int("19")
                            if (w != null && t != null && w > t) "Cannot be more than paid workers (Qn 19)" else null
                        }),
                    Question(
                        "21",
                        "How many hours a week the machine wasn't working when needed",
                        QType.INTEGER,
                        min = 1.0,
                        max = 24.0,
                        visibleIf = { lead.YNMotorAppliances == "Yes" }),     // Lead Qn 38 = Yes
                    Question(
                        "22",
                        "What have you done to grow your business since the loan?",
                        QType.MULTI,
                        listOf(
                            "Expanded current business",
                            "Added a new product or service",
                            "Reached new customers or markets",
                            "Bought machinery or productive asset",
                            "Increased stock or inventory",
                            "Hired a paid worker",
                            "Started using solar or other DRE",
                            "Started a second enterprise",
                            "None yet"
                        ),
                        exclusive = setOf("None yet")
                    ),
                )
            ),
           /* Section(
                "Section I — Business practices, asked again after 6 months (Qn 23–36)",
                listOf(
                    // "Asked if answered No previously": skipped when the Lead answer was already "Yes"
                    Question(
                        "23",
                        "Do you know how to work out your break-even ?",
                        QType.YES_NO,
                        YES_NOT_AWARE,
                        visibleIf = { lead.KnowsBreakEven != "Yes" }),
                    Question(
                        "24",
                        "Do you know how to plan your cash flow ?",
                        QType.YES_NO,
                        YES_NOT_AWARE,
                        visibleIf = { lead.KnowsCashFlowPlanning != "Yes" }),
                    Question(
                        "25",
                        "Do you know how to manage stock (inventory) — how much to buy and when?",
                        QType.YES_NO,
                        YES_NOT_AWARE,
                        visibleIf = { lead.KnowsInventoryManagement != "Yes" }),
                    Question(
                        "26",
                        "Do you regularily keep a register (digital also works) for recording your business sales and expenses?",
                        QType.YES_NO,
                        listOf("Yes", "No"),
                        visibleIf = { lead.KeepsRegister != "Yes" }),
                    Question(
                        "27",
                        "(Field worker) If she keeps a register, did you see it?",
                        QType.SINGLE,
                        listOf("Seen", "Not seen"),
                        visibleIf = { it["26"] == "Yes" && lead.RegisterSeen != "Seen" }),
                    Question(
                        "28",
                        "In the last 3 months, did you ever run short of money to buy stock or pay a business expense on time?",
                        QType.SINGLE,
                        listOf("Never", "Once or twice", "Often")
                    ),
                    Question(
                        "29",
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
                    Question(
                        "30",
                        "Do you have a separate bank account for your business transactions?",
                        QType.YES_NO,
                        listOf("Yes", "No"),
                        visibleIf = { lead.SeparateBusinessAccount != "Yes" }),
                    Question(
                        "31", "How are the enterprise's transactions usually made?", QType.SINGLE,
                        listOf("Mostly cash", "Mostly UPI or bank", "Mixed")
                    ),
                    Question(
                        "32",
                        "Is the enterprise registered under Udyam (MSME registration)?",
                        QType.SINGLE,
                        listOf("Yes", "No", "Process initiated"),
                        visibleIf = { lead.UdyamRegistered != "Yes" }),
                    Question(
                        "33", "Why have you not registered under Udyam?", QType.SINGLE,
                        listOf(
                            "Lack of awareness",
                            "Don't know the process",
                            "Worried about tax or scrutiny",
                            "No benefit seen",
                            "Missing documents",
                            "Other (please specify)"
                        ),
                        visibleIf = { it["32"] == "No" }),
                    Question(
                        "34", "Have you ever filed an Income Tax Return (ITR)?", QType.SINGLE,
                        listOf(
                            "Yes, for the last financial year", "No, but planning for coming cycle",
                            "Never filed", "Don't know"
                        )
                    ),
                    Question(
                        "35",
                        "Who decides how the income from your business is spent?",
                        QType.SINGLE,
                        listOf("Myself", "Jointly with family", "Spouse or another family member")
                    ),
                    Question(
                        "36",
                        "In the last 6 months, have you visited a bank or lender on your own?",
                        QType.YES_NO,
                        listOf("Yes", "No")
                    ),
                )
            )*/
        )
    }

    // ───────── auto values (Qn 1 and Qn 6): editable defaults ─────────
    val derivedIds = setOf("1", "6")

    fun derive(post: TblPostExpansion?): (Answers) -> Map<String, String> = { a ->
        val out = mutableMapOf<String, String>()
        if (post?.ApplicationStatus == "Approved") {
            instalmentsDue(post)?.let { out["1"] = it.toString() }
            outstanding(post, a.int("2"))?.let { out["6"] = it.toString() }
        }
        out
    }

    /** Instalments whose due date has passed: from first due date, Monthly(1) / Quarterly(3), capped at total. */
    private fun instalmentsDue(p: TblPostExpansion): Int? {
        val first = dateOrNull(p.FirstInstalmentDueDate) ?: return null
        val today = LocalDate.now()
        if (today.isBefore(first)) return 0
        val step = if (p.RepaymentFrequency == "Quarterly") 3 else 1
        val n = ChronoUnit.MONTHS.between(first, today).toInt() / step + 1
        return p.TotalInstalments?.let { minOf(n, it) } ?: n
    }

    /** Reducing-balance estimate: P(1+i)^n − EMI·((1+i)^n − 1)/i  (editable, it is only an estimate). */
    private fun outstanding(p: TblPostExpansion, paid: Int?): Long? {
        if (paid == null) return null
        val principal = p.LoanAmountDisbursed?.toDouble() ?: return null
        val emi = p.EmiAmount?.toDouble() ?: return null
        val perYear = if (p.RepaymentFrequency == "Quarterly") 4 else 12
        val i = (p.RateOfInterest ?: 0f).toDouble() / 100.0 / perYear
        val bal = if (i == 0.0) principal - emi * paid
        else principal * (1 + i).pow(paid) - emi * ((1 + i).pow(paid) - 1) / i
        return bal.coerceAtLeast(0.0).roundToLong()
    }
}