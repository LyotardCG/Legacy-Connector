package legacyconnector.v1_12_2.com.mojang.realmsclient.exception;

/** The Realms service refused a request or could not be reached. */
public class RealmsServiceException extends Exception {
    public final int httpResultCode;
    public final String httpResponseContent;
    /** The service's own error number, -1 without one. */
    public final int errorCode;
    public final String errorMsg;

    public RealmsServiceException(int httpResultCode, String httpResponseText, int errorCode, String errorMsg) {
        super(httpResponseText);
        this.httpResultCode = httpResultCode;
        this.httpResponseContent = httpResponseText;
        this.errorCode = errorCode;
        this.errorMsg = errorMsg;
    }

    public static RealmsServiceException mcc$of(com.mojang.realmsclient.exception.RealmsServiceException modern) {
        var error = modern.realmsError;
        int http = error instanceof com.mojang.realmsclient.client.RealmsError.CustomError c ? c.httpCode()
                : error instanceof com.mojang.realmsclient.client.RealmsError.ErrorWithJsonPayload j ? j.httpCode()
                : error instanceof com.mojang.realmsclient.client.RealmsError.ErrorWithRawPayload r ? r.httpCode()
                : error.errorCode();
        var legacy = new RealmsServiceException(http, error.logMessage(), error instanceof com.mojang.realmsclient.client.RealmsError.ErrorWithJsonPayload j ? j.code() : -1,
                error.errorMessage().getString());
        legacy.initCause((Throwable) (Object) modern); // a cast at run time: else the verifier loads the client-only class
        return legacy;
    }

    @Override
    public String toString() {
        return errorCode == -1 ? "Realms (" + httpResultCode + ") " + httpResponseContent : errorMsg + " - " + errorCode;
    }
}
