package cc.fascinated.fascinatedutils.common.util;

import com.mojang.blaze3d.platform.MacosUtil;
import lombok.experimental.UtilityClass;

@UtilityClass
public class ClientUtils {

    public static boolean isMacOS() {
        return MacosUtil.IS_MACOS;
    }
}
