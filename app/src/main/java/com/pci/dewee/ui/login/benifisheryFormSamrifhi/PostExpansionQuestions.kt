package com.pci.dewee.ui.login.benifisheryFormSamrifhi

import com.pci.dewee.ui.login.TblBeneficiary


/**
 * Tab "2. Post business expansion"  (Qn 1–36).
 * Qn ids == "Qn No." column, visibleIf == "Flow/ Logic" column.
 */
object PostExpansionQuestions {

    private val YES_NO = listOf("Yes", "No")
    private val PRODUCTS = listOf(
        "Savings account", "Fixed or recurring deposit", "Insurance", "Pension scheme (e.g. APY)", "Credit card", "UPI"
    )
    private val SCHEMES = listOf(
        "Mudra Loan", "PMEGP", "SHG or CLF bank loan", "Kisan Credit Card",
        "Bank working-capital loan (CC/OD)", "MFI or NBFC loan"
    )
    private val LOAN_CHECKS = listOf(
        "Interest rate", "Collateral", "Repayment capacity", "Total amount to repay incl. charges",
        "Loan tenure", "Penalty for late payment"
    )

    fun build(lead: TblBeneficiary): List<Section> {
        val loan: (Answers) -> Boolean = { "Loan" in it.multi("1") }                     // Qn 6–13
        val approved: (Answers) -> Boolean = { loan(it) && it["13"] == "Approved" }        // Qn 15–29
        val rejected: (Answers) -> Boolean = { loan(it) && it["13"] == "Rejected" }        // Qn 14
        val machinery: (Answers) -> Boolean = { "Machinery technology or equipment" in it.multi("3") }  // Qn 4–5

        return listOf(
            Section(
                "Section E — Loan details (Qn 1–29)",
                listOf(
                    Question(
                        "1", "How was the expansion paid for?", QType.MULTI,
                        listOf("Own savings", "Loan", "Subsidy")
                    ),
                    Question(
                        "2", "Why did you not apply for a loan?", QType.MULTI,
                        listOf(
                            "Did not need money",
                            "Do not want to take debt",
                            "Did not know how to apply",
                            "Documents missing",
                            "Bank or lender refused to take my application",
                            "Family did not agree",
                            "Could not travel to the bank",
                            "Interest too high",
                            "Other (specify)"
                        ),
                        visibleIf = { "Loan" !in it.multi("1") }),
                    Question(
                        "3", "What is the expansion activity that was done", QType.MULTI,
                        listOf(
                            "Solar or DRE",
                            "Raw material or stock",
                            "Machinery technology or equipment",
                            "Renovate or expand shop",
                            "New premises",
                            "Vehicle or transport",
                            "Other (please specify)"
                        ),
                        hint = "Select all that apply. If Solar or DRE is selected, the DEWEE installation form follows."
                    ),
                    Question(
                        "4",
                        "Specify the new machine / equipment",
                        QType.TEXT,
                        visibleIf = machinery
                    ),
                    Question(
                        "5", "Cost of the machinery/ technology", QType.DECIMAL, hint = "₹",
                        min = 0.0, visibleIf = machinery
                    ),

                    Question(
                        "6", "Source / institution of the loan", QType.SINGLE,
                        listOf(
                            "Public sector bank", "Gramin bank", "Cooperative bank", "Private bank",
                            "SHG or CLF (bank-linked)", "MFI / NBFC", "Other (please specify)"
                        ),
                        visibleIf = loan
                    ),
                    Question(
                        "7", "Who helped you with this loan application?", QType.MULTI,
                        listOf(
                            "PCI/DEWEE/SAMRIDDHI field staff",
                            "SHG",
                            "VO",
                            "CLF",
                            "Bank or lender staff",
                            "Bank Sakhi / business correspondent",
                            "Family member",
                            "Agent or middleman",
                            "No one, I applied on my own",
                            "Other (specify)"
                        ),
                        exclusive = setOf("No one, I applied on my own"), visibleIf = loan
                    ),
                    Question(
                        "8",
                        "Name of the institution and branch (e.g. SBI, Gosaiganj)",
                        QType.TEXT,
                        visibleIf = loan
                    ),
                    Question(
                        "9", "Which loan product / scheme is this?", QType.SINGLE,
                        listOf(
                            "Solar-DRE loan", "Mudra Loan", "PMEGP", "Working-capital loan",
                            "MFI individual loan", "Other (please specify)"
                        ),
                        visibleIf = loan
                    ),
                    Question(
                        "10", "Main reason for choosing this institution", QType.SINGLE,
                        listOf(
                            "Zero or lower interest rate",
                            "Easier application",
                            "Lower or no collateral",
                            "Faster processing",
                            "Existing relationship",
                            "Recommended by SHG-VO-CLF",
                            "Other (please specify)"
                        ),
                        visibleIf = loan
                    ),
                    Question(
                        "11",
                        "Loan application date (date of final submission)",
                        QType.DATE,
                        visibleIf = loan
                    ),
                    Question(
                        "12",
                        "Loan amount applied for",
                        QType.DECIMAL,
                        hint = "₹",
                        min = 0.0,
                        visibleIf = loan
                    ),
                    Question(
                        "13",
                        "Application status",
                        QType.SINGLE,
                        listOf("Approved", "Rejected"),
                        visibleIf = loan
                    ),
                    Question(
                        "14", "If not approved, what reason did the lender give?", QType.MULTI,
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
                        exclusive = setOf("Not told a reason"), visibleIf = rejected
                    ),

                    Question(
                        "15",
                        "Loan sanction date",
                        QType.DATE,
                        hint = "Should be after application date",
                        visibleIf = approved,
                        validate = { a ->
                            val app = dateOrNull(a["11"]);
                            val d = dateOrNull(a["15"])
                            if (app != null && d != null && d.isBefore(app)) "Sanction date cannot be before the application date" else null
                        }),
                    Question(
                        "16",
                        "Loan disbursement date",
                        QType.DATE,
                        hint = "Should be after sanction date",
                        visibleIf = approved,
                        validate = { a ->
                            val s = dateOrNull(a["15"]);
                            val d = dateOrNull(a["16"])
                            if (s != null && d != null && d.isBefore(s)) "Disbursement date cannot be before the sanction date" else null
                        }),
                    Question(
                        "17",
                        "Loan amount disbursed",
                        QType.DECIMAL,
                        hint = "₹ (min 4 digits)",
                        min = 0.0,
                        visibleIf = approved,
                        validate = { a ->
                            if ((a["17"]
                                    ?: "").substringBefore('.').length < 4
                            ) "Minimum 4 digits" else null
                        }),
                    Question(
                        "18",
                        "Rate of interest",
                        QType.DECIMAL,
                        hint = "% per year",
                        min = 0.0,
                        visibleIf = approved
                    ),
                    Question(
                        "19",
                        "Interest Type",
                        QType.SINGLE,
                        listOf("Fixed", "Floating", "Don't know"),
                        visibleIf = approved
                    ),
                    Question(
                        "20",
                        "Loan tenure",
                        QType.INTEGER,
                        hint = "Months",
                        min = 1.0,
                        visibleIf = approved
                    ),
                    Question(
                        "21",
                        "Repayment frequency",
                        QType.SINGLE,
                        listOf("Monthly", "Quarterly"),
                        visibleIf = approved
                    ),
                    Question(
                        "22",
                        "EMI / instalment amount",
                        QType.DECIMAL,
                        hint = "₹",
                        min = 0.0,
                        visibleIf = approved
                    ),
                    Question(
                        "23",
                        "Total number of instalments",
                        QType.INTEGER,
                        min = 1.0,
                        visibleIf = approved
                    ),
                    Question(
                        "24",
                        "Date the first instalment is due",
                        QType.DATE,
                        visibleIf = approved
                    ),
                    Question(
                        "25", "Collateral or guarantee provided", QType.SINGLE,
                        listOf(
                            "No collateral or guarantee",
                            "SHG group guarantee",
                            "Personal guarantor",
                            "Asset collateral (land, property, equipment, etc.)",
                            "Other (specify)",
                            "Don't know"
                        ),
                        visibleIf = approved
                    ),
                    Question(
                        "26",
                        "Processing fee charged",
                        QType.NUMBER_OR_CHOICE,
                        hint = "₹; enter 0 if none",
                        extraChoices = listOf("Don't know"),
                        min = 0.0,
                        visibleIf = approved
                    ),
                    Question(
                        "27",
                        "GST charged on fees",
                        QType.SINGLE,
                        listOf("Yes", "No", "Not Aware"),
                        visibleIf = approved
                    ),
                    Question(
                        "28",
                        "Any other charges deducted or paid (e.g. insurance, documentation, stamp duty)",
                        QType.DECIMAL,
                        hint = "₹ — enter 0 if none",
                        min = 0.0,
                        visibleIf = approved
                    ),
                    Question(
                        "28.a", "Type of the other charge", QType.TEXT,
                        visibleIf = { approved(it) && (it["28"]?.toDoubleOrNull() ?: 0.0) > 0.0 }),
                    Question(
                        "29", "Annual Percentage Rate (APR)", QType.NUMBER_OR_CHOICE, hint = "%",
                        extraChoices = listOf("Don't know"), min = 0.0, visibleIf = approved
                    ),
                )
            ),
            Section(
                "Section F — Credit awareness after taking the loan (Qn 30–36)",
                listOf(
                    Question(
                        "30",
                        "Which of these business loans or schemes have you heard of?",
                        QType.MULTI,
                        SCHEMES + "None",
                        exclusive = setOf("None")
                    ),
                    Question(
                        "31", "Which of these financial products have you heard of?", QType.MULTI,
                        PRODUCTS + "None", exclusive = setOf("None")
                    ),
                    Question(
                        "32",
                        "Which of these financial products do you currently use?",
                        QType.MULTI,
                        PRODUCTS + "None",
                        // only products selected in Qn 31
                        optionsProvider = { a -> PRODUCTS.filter { it in a.multi("31") } + "None" },
                        exclusive = setOf("None")
                    ),
                    /*Question(
                        "33", "Are you aware of your CIBIL score?", QType.YES_NO, YES_NO,
                        visibleIf = { lead.AwareOfCibil == "No" }),            // only if Lead Qn 88 = No
                    Question(
                        "34", "Specify your CIBIL score", QType.INTEGER, required = false,
                        min = 300.0, max = 900.0,
                        visibleIf = { it["33"] == "Yes" || lead.AwareOfCibil == "Yes" }),
                    Question(
                        "35", "Before taking a loan, what would you check?", QType.MULTI,
                        LOAN_CHECKS + "None of the above", exclusive = setOf("None of the above")
                    ),
                    Question("36", "Image of the expansion done", QType.IMAGE),*/
                )
            )
        )
    }
}