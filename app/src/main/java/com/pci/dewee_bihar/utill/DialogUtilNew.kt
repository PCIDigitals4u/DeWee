package com.pci.dewee_bihar.utill

import android.app.Activity
import android.os.CountDownTimer
import android.os.Looper
import android.util.Log
import android.view.View
import cn.pedant.SweetAlert.SweetAlertDialog
import com.pci.dewee_bihar.R

object DialogUtilNew {

    internal var m_cProgressBar: SweetAlertDialog? = null
    internal var timer: CountDownTimer? = null
    private var i = -1

    @JvmOverloads
    fun displayProgress(
        pContext: Activity?,
        message: String = "कृपया प्रतीक्षा करें...<br/>डेटा अपडेट हो रहा है"
    ) {

        if (null == m_cProgressBar) {
            if (pContext == null) return
            if (pContext.isFinishing)
                return
            m_cProgressBar = SweetAlertDialog(pContext, SweetAlertDialog.PROGRESS_TYPE)
            m_cProgressBar!!.setCancelable(false)

            m_cProgressBar!!.titleText = "<b><font color='#000000'>$message</font></b>"
            m_cProgressBar!!.show()
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_CONFIRM).visibility = View.GONE
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_NEGATIVE).visibility = View.GONE
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_CANCEL).visibility = View.GONE
            timer = object : CountDownTimer((800 * 7).toLong(), 800) {
                override fun onTick(millisUntilFinished: Long) {
                    // you can change the progress bar color by ProgressHelper every 800 millis
                    i++
                    when (i) {
                        0 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(R.color.main_blue_color, pContext.theme)

                        1 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(
                                R.color.material_deep_teal_50,
                                pContext.theme
                            )

                        2 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(R.color.red_logout, pContext.theme)

                        3 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(
                                R.color.material_deep_purple_50,
                                pContext.theme
                            )

                        4 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(
                                R.color.material_blue_grey_95,
                                pContext.theme
                            )

                        5 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(
                                R.color.main_orange_light_color,
                                pContext.theme
                            )

                        6 -> m_cProgressBar!!.progressHelper.barColor =
                            pContext.resources.getColor(R.color.red_logout, pContext.theme)
                    }
                }

                override fun onFinish() {
                    i = -1
                    timer!!.start()
                }
            }.start()
        } else {
            m_cProgressBar = SweetAlertDialog(pContext, SweetAlertDialog.PROGRESS_TYPE)
            m_cProgressBar!!.setCancelable(false)
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_CONFIRM).visibility = View.GONE
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_NEGATIVE).visibility = View.GONE
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_CANCEL).visibility = View.GONE
            m_cProgressBar!!.titleText = message
        }
    }

    @JvmOverloads
    fun displayProgressWithMessage(pContext: Activity?, message: String) {

        if (null == m_cProgressBar) {
            if (pContext == null) return
            if (pContext.isFinishing)
                return
            m_cProgressBar = SweetAlertDialog(pContext, SweetAlertDialog.PROGRESS_TYPE)
            m_cProgressBar!!.setCancelable(false)
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_CONFIRM).visibility = View.GONE
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_NEGATIVE).visibility = View.GONE
            m_cProgressBar!!.getButton(SweetAlertDialog.BUTTON_CANCEL).visibility = View.GONE
            m_cProgressBar!!.titleText = message
            m_cProgressBar!!.show()

        } else {
            m_cProgressBar!!.titleText = message
        }
    }

    fun stopProgressDisplayNew(pContext: Activity?, message: String) {
        if (timer != null) {
            timer!!.cancel()
        }
        if (null != m_cProgressBar) {
            try {
                if (AppConstant.successDialogView) {
                    m_cProgressBar!!.dismiss()
                    m_cProgressBar = null

                    pContext!!.runOnUiThread {
                        val disabledBtnDialog =
                            SweetAlertDialog(pContext, SweetAlertDialog.SUCCESS_TYPE)
                        disabledBtnDialog.setTitleText("Success !!")
                            .setContentText(message)
                            .show()
                        disabledBtnDialog.setCancelable(true)
                        disabledBtnDialog.getButton(SweetAlertDialog.BUTTON_CONFIRM).visibility =
                            View.GONE
                        disabledBtnDialog.getButton(SweetAlertDialog.BUTTON_NEGATIVE).visibility =
                            View.GONE
                        disabledBtnDialog.getButton(SweetAlertDialog.BUTTON_CANCEL).visibility =
                            View.GONE
                        android.os.Handler(Looper.getMainLooper()).postDelayed({
                            Log.i("TAG", "dismiss: called")
                            disabledBtnDialog.dismissWithAnimation()
                        }, 1200)
                    }
                } else {
                    m_cProgressBar!!.dismissWithAnimation()
                    m_cProgressBar = null
                }
            } catch (ignored: Exception) {
                ignored.printStackTrace()
                m_cProgressBar = null
            }
        }
    }

    fun stopProgressDisplay() {
        if (timer != null) {
            timer!!.cancel()
        }
        if (null != m_cProgressBar) {
            try {
                m_cProgressBar!!.dismissWithAnimation()
                m_cProgressBar = null

            } catch (ignored: Exception) {
                ignored.printStackTrace()
                m_cProgressBar = null
            }
        }

    }
}