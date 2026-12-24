package top.hugstars.phonestatus.config

/**
 * 版本更新接口配置
 * @property UPDATE_CHECK_URL 更新检测接口地址，留空时点击检查更新会提示未配置
 * @property UPDATE_DOWNLOAD_URL 固定下载地址，留空时使用检测接口返回的下载地址
 */
object UpdateConfig {
    /** 更新检测接口地址，配置后无需修改界面即可生效 */
    const val UPDATE_CHECK_URL = "https://worker.hugstars.top/api/phonestatus/update"

    /** 可选固定下载地址，留空时使用检测接口返回的地址 */
    const val UPDATE_DOWNLOAD_URL = ""
}
