package net.hwyz.iov.cloud.mkt.points.service.common.util;

import cn.hutool.crypto.digest.DigestUtil;

import java.util.Arrays;

/**
 * 幂等命令指纹：同一 requestId 携带不同命令时判定冲突（AC-007）。
 * <p>
 * 指纹只包含命令语义字段，不包含调用时间等易变字段；不落库原始命令。
 *
 * @author hwyz_leo
 */
public final class PointsCommandHash {

    private PointsCommandHash() {
    }

    /**
     * 计算命令指纹
     *
     * @param parts 命令语义字段（顺序固定）
     * @return SHA-256 十六进制
     */
    public static String of(String... parts) {
        String canonical = String.join("|", Arrays.stream(parts)
                .map(part -> part == null ? "" : part.trim())
                .toList());
        return DigestUtil.sha256Hex(canonical);
    }
}
