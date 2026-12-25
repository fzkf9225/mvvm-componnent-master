package io.coderf.arklab.core.network.impl;

import android.net.ParseException;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import org.json.JSONException;

import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

import io.coderf.arklab.common.base.BaseException;
import io.coderf.arklab.common.bean.Code.ResponseCode;
import io.coderf.arklab.core.network.inter.ExceptionConverter;
import kotlinx.coroutines.TimeoutCancellationException;
import okhttp3.ResponseBody;
import retrofit2.HttpException;
import retrofit2.Response;

/**
 * 统一异常转换。
 * <p>
 * 部分接口在 HTTP 非 2xx（如 500）时仍返回业务 JSON（code/msg），
 * 需优先解析 errorBody，避免一律提示「服务器或网络异常」。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2025/10/11 10:41
 * @updated 2026/12/18
 */
public class DefaultExceptionConverter implements ExceptionConverter {
    @Override
    public BaseException convert(Throwable e) {
        if (e instanceof BaseException) {
            return (BaseException) e;
        }
        if (e instanceof HttpException) {
            HttpException httpException = (HttpException) e;
            BaseException business = parseHttpBusinessError(httpException);
            if (business != null) {
                return business;
            }
            if (httpException.code() == 401) {
                return unauthorized(httpException);
            }
            return BaseException.asNetworkError(e);
        } else if (e instanceof TimeoutCancellationException) {
            return BaseException.asTimeoutError(e);
        } else if (e instanceof SSLException) {
            return new BaseException(
                    BaseException.ErrorType.SSL_ERROR.getMsg(),
                    e,
                    BaseException.ErrorType.SSL_ERROR.getCode());
        } else if (e instanceof ConnectException
                || e instanceof UnknownHostException
                || e instanceof SocketException) {
            return BaseException.asConnectError(e);
        } else if (e instanceof SocketTimeoutException) {
            return BaseException.asTimeoutError(e);
        } else if (e instanceof InterruptedIOException) {
            return BaseException.asTimeoutError(e);
        } else if (e instanceof JsonParseException || e instanceof JSONException || e instanceof ParseException) {
            return BaseException.asParseError(e);
        } else if (e != null) {
            // NPE 等 message 常为 null，避免 UI 只显示笼统的「检测到未知错误」
            String msg = e.getMessage();
            if (isEmpty(msg)) {
                msg = e.getClass().getSimpleName();
            }
            return new BaseException(msg, e, BaseException.ErrorType.OTHER.getCode());
        } else {
            return new BaseException(BaseException.ErrorType.OTHER);
        }
    }

    /**
     * 将 HTTP 失败状态与响应体转为 {@link BaseException}，供上传等非 Retrofit 调用复用。
     * <p>优先解析业务 JSON 的 {@code code/msg}；解析不到且状态码为 401 时记为登录过期；
     * 其余情况用响应原文或 {@code HTTP {code}} 作为文案，错误码为 HTTP 状态码。</p>
     *
     * @param httpCode HTTP 状态码
     * @param body     响应体文本，可为 null / 空
     * @return 非空业务异常
     */
    public BaseException convertHttpFailure(int httpCode, String body) {
        BaseException business = parseBusinessErrorBody(body, httpCode, null);
        if (business != null) {
            return business;
        }
        if (httpCode == 401) {
            return unauthorized(null);
        }
        String message = isEmpty(body) ? ("HTTP " + httpCode) : body;
        return new BaseException(message, String.valueOf(httpCode));
    }

    /**
     * 从 HttpException 的 errorBody 解析业务错误（msg / message / code）。
     *
     * @return 能解析出业务文案则返回；否则 null，走通用网络异常或 401 兜底
     */
    private BaseException parseHttpBusinessError(HttpException httpException) {
        try {
            Response<?> response = httpException.response();
            if (response == null) {
                return null;
            }
            ResponseBody errorBody = response.errorBody();
            if (errorBody == null) {
                return null;
            }
            return parseBusinessErrorBody(errorBody.string(), httpException.code(), httpException);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 解析业务失败 JSON。须能读出文案才视为业务错误，避免空壳 body 误判。
     *
     * @param text     响应文本
     * @param httpCode HTTP 状态码，body 无业务码时回退使用
     * @param cause    原始异常，可为 null
     * @return 解析成功返回业务异常；否则 null
     */
    private BaseException parseBusinessErrorBody(String text, int httpCode, Throwable cause) {
        if (isEmpty(text)) {
            return null;
        }
        try {
            JsonElement root = JsonParser.parseString(text);
            if (root == null || !root.isJsonObject()) {
                return null;
            }
            JsonObject obj = root.getAsJsonObject();
            String msg = firstNonEmptyString(obj, "msg", "message", "error_description", "errorMsg");
            if (isEmpty(msg)) {
                return null;
            }
            String code = firstNonEmptyString(obj, "code", "error");
            if (isEmpty(code)) {
                code = String.valueOf(httpCode);
            }
            if (cause != null) {
                return new BaseException(msg, cause, code);
            }
            return new BaseException(msg, code);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * HTTP 401 且无业务信封时的登录过期异常。错误码固定 {@code 401}，与 Host 登录过期判断对齐。
     */
    private static BaseException unauthorized(Throwable cause) {
        String message = BaseException.ErrorType.TOKEN_ERROR.getMsg();
        if (cause != null) {
            return new BaseException(message, cause, ResponseCode.TOKEN_ERROR);
        }
        return new BaseException(message, ResponseCode.TOKEN_ERROR);
    }

    private static boolean isEmpty(String value) {
        return value == null || value.length() == 0;
    }

    private static String firstNonEmptyString(JsonObject obj, String... keys) {
        for (String key : keys) {
            if (!obj.has(key) || obj.get(key).isJsonNull()) {
                continue;
            }
            JsonElement el = obj.get(key);
            if (el.isJsonPrimitive()) {
                String value = el.getAsString();
                if (!isEmpty(value)) {
                    return value;
                }
            }
        }
        return null;
    }
}
