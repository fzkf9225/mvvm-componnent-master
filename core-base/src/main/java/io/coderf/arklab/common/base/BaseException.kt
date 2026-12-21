package io.coderf.arklab.common.base

/**
 * 自定义异常封装。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/21 17:56
 */
open class BaseException : RuntimeException {

    /**
     * 业务 / 网络错误类型与默认文案。
     *
     * @param code 错误码
     * @param msg 默认错误信息
     */
    enum class ErrorType(
        /** 错误码。 */
        val code: String,
        /** 默认错误信息。 */
        val msg: String
    ) {
        PARSE_ERROR("1001", "解析数据时发生异常！"),
        BAD_NETWORK("1002", "服务器或网络异常，请检查后再试！"),
        CONNECT_ERROR("1003", "服务器连接失败或未知主机异常！"),
        CONNECT_TIMEOUT("1004", "请求超时，请检查网络环境或稍后再试！"),
        OTHER("1005", "检测到未知错误"),
        REQUEST_ERROR("1006", "请求失败，请稍后再试！"),
        TOKEN_ERROR("1007", "登录超时或登录信息已过期！"),
        DJI_ERROR("1008", "大疆设备异常"),
        DJI_MEDIA_ERROR("1009", "大疆媒体管理异常"),
        OSS_ERROR("1010", "OSS服务异常"),
        STS_ERROR("1011", "STS服务异常"),
        OSS_FILE_NOT_FIND_ERROR("1012", "未查找到本地文件信息或本地文件不存在"),
        MQTT_CONNECTING_ERROR("1013", "mqtt服务连接异常！"),
        MQTT_DIS_CONNECTING_ERROR("1014", "mqtt失去连接！"),
        WEBSOCKET_SUBSCRIBE_ERROR("1015", "socket订阅异常！"),
        WEBSOCKET_NO_PERMISSION_ERROR("1016", "暂无权限"),
        NOT_FOUND("1017", "暂无数据"),
        DELETE_SUCCESS("1018", "删除成功"),
        DOWNLOAD_URL_404("1019", "下载地址错误"),
        DOWNLOAD_NOT_PERMISSION("1020", "请先同意文件管理权限"),
        DOWNLOADING_ERROR("1021", "检测到当前文件已有下载任务正在进行中"),
        UNAUTHORIZED("1101", "未授权访问"),
        FORBIDDEN("1102", "访问被禁止"),
        LOGIN_FAILED("1103", "登录失败"),
        ACCOUNT_LOCKED("1104", "账号已被锁定"),
        SESSION_EXPIRED("1105", "会话已过期"),
        VALIDATION_ERROR("1201", "数据验证失败"),
        PARAMETER_MISSING("1202", "参数缺失"),
        PARAMETER_INVALID("1203", "参数无效"),
        DATA_DUPLICATE("1204", "数据重复"),
        FILE_UPLOAD_ERROR("1301", "文件上传失败"),
        FILE_DOWNLOAD_ERROR("1302", "文件下载失败"),
        FILE_SIZE_EXCEEDED("1303", "文件大小超出限制"),
        FILE_FORMAT_UNSUPPORTED("1304", "文件格式不支持"),
        FILE_NOT_FOUND("1305", "文件不存在"),
        FILE_READ_ERROR("1306", "文件读取失败"),
        FILE_WRITE_ERROR("1307", "文件写入失败"),
        DATABASE_ERROR("1401", "数据库操作异常"),
        RECORD_NOT_FOUND("1402", "记录不存在"),
        CONSTRAINT_VIOLATION("1403", "数据约束冲突"),
        BUSINESS_ERROR("1501", "业务逻辑异常"),
        OPERATION_NOT_ALLOWED("1502", "操作不允许"),
        INSUFFICIENT_BALANCE("1503", "余额不足"),
        RESOURCE_EXHAUSTED("1504", "资源已耗尽"),
        SERVICE_UNAVAILABLE("1505", "服务暂不可用"),
        THIRD_PARTY_ERROR("1601", "第三方服务异常"),
        PAYMENT_ERROR("1602", "支付服务异常"),
        SMS_SEND_ERROR("1603", "短信发送失败"),
        EMAIL_SEND_ERROR("1604", "邮件发送失败"),
        CAMERA_ERROR("1701", "相机异常"),
        GPS_ERROR("1702", "GPS定位异常"),
        SENSOR_ERROR("1703", "传感器异常"),
        STORAGE_ERROR("1704", "存储空间不足"),
        BATTERY_LOW("1705", "电量不足"),
        NETWORK_UNAVAILABLE("1801", "网络不可用"),
        SSL_ERROR("1802", "SSL证书错误"),
        PROXY_ERROR("1803", "代理服务器错误"),
        MEMORY_OVERFLOW("1901", "内存溢出"),
        CPU_OVERLOAD("1902", "CPU过载"),
        SYSTEM_BUSY("1903", "系统繁忙"),
        USER_CANCELED("2001", "用户取消操作"),
        OPERATION_TIMEOUT("2002", "操作超时"),
        RETRY_EXCEEDED("2003", "重试次数超限"),
        VERSION_TOO_LOW("2101", "版本过低，请升级"),
        UPDATE_REQUIRED("2102", "需要强制更新"),
        UPDATE_AVAILABLE("2103", "有新版本可用"),
        PERMISSION_DENIED("2201", "权限不足"),
        LOCATION_PERMISSION_DENIED("2202", "位置权限未授权"),
        CAMERA_PERMISSION_DENIED("2203", "相机权限未授权"),
        STORAGE_PERMISSION_DENIED("2204", "存储权限未授权"),
        CONFIG_ERROR("2301", "配置错误"),
        ENVIRONMENT_ERROR("2302", "环境配置异常");
    }

    /** 错误信息。 */
    val errorMsg: String?

    /** 错误码。 */
    val errorCode: String?

    /**
     * @param errorMsg 错误信息
     * @param cause 原因
     */
    constructor(errorMsg: String?, cause: Throwable?) : super(errorMsg, cause) {
        this.errorMsg = errorMsg
        this.errorCode = ErrorType.OTHER.code
    }

    /**
     * @param message 错误信息
     * @param cause 原因
     * @param errorCode 错误码
     */
    constructor(message: String?, cause: Throwable?, errorCode: String?) : super(message, cause) {
        this.errorCode = errorCode
        this.errorMsg = message
    }

    /**
     * @param message 错误信息
     * @param errorCode 错误码
     */
    constructor(message: String?, errorCode: String?) : super(message) {
        this.errorCode = errorCode
        this.errorMsg = message
    }

    /** 使用 [ErrorType] 的默认文案与错误码。 */
    constructor(errorType: ErrorType) : this(errorType.msg, errorType.code)

    /**
     * @param errorType 错误类型
     * @param cause 原因
     */
    constructor(errorType: ErrorType, cause: Throwable?) : this(
        errorType.msg,
        cause,
        errorType.code
    )

    /**
     * @param errorType 错误类型（取其错误码）
     * @param customMsg 自定义文案
     */
    constructor(errorType: ErrorType, customMsg: String?) : this(customMsg, errorType.code)

    /**
     * @param errorType 错误类型（取其错误码）
     * @param customMsg 自定义文案
     * @param cause 原因
     */
    constructor(errorType: ErrorType, customMsg: String?, cause: Throwable?) : this(
        customMsg,
        cause,
        errorType.code
    )

    override fun toString(): String {
        return "BaseException{" +
                "errorMsg='" + errorMsg + '\'' +
                ", errorCode='" + errorCode + '\'' +
                '}'
    }

    companion object {
        /** 解析失败。 */
        @JvmStatic
        fun asParseError(cause: Throwable?): BaseException {
            return BaseException(ErrorType.PARSE_ERROR, cause)
        }

        /** 网络异常。 */
        @JvmStatic
        fun asNetworkError(cause: Throwable?): BaseException {
            return BaseException(ErrorType.BAD_NETWORK, cause)
        }

        /** 连接失败。 */
        @JvmStatic
        fun asConnectError(cause: Throwable?): BaseException {
            return BaseException(ErrorType.CONNECT_ERROR, cause)
        }

        /** 请求超时。 */
        @JvmStatic
        fun asTimeoutError(cause: Throwable?): BaseException {
            return BaseException(ErrorType.CONNECT_TIMEOUT, cause)
        }

        /** Token 过期。 */
        @JvmStatic
        fun asTokenError(): BaseException {
            return BaseException(ErrorType.TOKEN_ERROR)
        }

        /** 未授权。 */
        @JvmStatic
        fun asUnauthorized(): BaseException {
            return BaseException(ErrorType.UNAUTHORIZED)
        }

        /** 登录失败。 */
        @JvmStatic
        fun asLoginFailed(): BaseException {
            return BaseException(ErrorType.LOGIN_FAILED)
        }

        /** 文件上传失败。 */
        @JvmStatic
        fun asFileUploadError(cause: Throwable?): BaseException {
            return BaseException(ErrorType.FILE_UPLOAD_ERROR, cause)
        }

        /** 文件不存在。 */
        @JvmStatic
        fun asFileNotFound(): BaseException {
            return BaseException(ErrorType.FILE_NOT_FOUND)
        }

        /** 权限不足。 */
        @JvmStatic
        fun asPermissionDenied(): BaseException {
            return BaseException(ErrorType.PERMISSION_DENIED)
        }

        /** 位置权限未授权。 */
        @JvmStatic
        fun asLocationPermissionDenied(): BaseException {
            return BaseException(ErrorType.LOCATION_PERMISSION_DENIED)
        }

        /** 业务错误。 */
        @JvmStatic
        fun asBusinessError(customMsg: String?): BaseException {
            return BaseException(ErrorType.BUSINESS_ERROR, customMsg)
        }

        /** 操作不允许。 */
        @JvmStatic
        fun asOperationNotAllowed(): BaseException {
            return BaseException(ErrorType.OPERATION_NOT_ALLOWED)
        }

        /** 网络不可用。 */
        @JvmStatic
        fun asNetworkUnavailable(): BaseException {
            return BaseException(ErrorType.NETWORK_UNAVAILABLE)
        }

        /** 系统繁忙。 */
        @JvmStatic
        fun asSystemBusy(): BaseException {
            return BaseException(ErrorType.SYSTEM_BUSY)
        }
    }
}
