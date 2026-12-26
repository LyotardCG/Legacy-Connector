package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import java.util.concurrent.Callable;
import legacyconnector.v1_12_2.net.minecraft.crash.ICrashReportDetail;

/** A section mods add to crash reports: its label and, when called, its text. */
public interface ICrashCallable extends ICrashReportDetail<String>, Callable<String> {
    @Override
    String call() throws Exception;

    String getLabel();
}
