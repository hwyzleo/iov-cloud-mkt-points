package net.hwyz.iov.cloud.mkt.points.service.common.util;

import com.github.pagehelper.Page;

import java.util.List;
import java.util.function.Function;

/**
 * 分页感知列表映射：转换元素类型时保留 PageHelper 分页元数据。
 * <p>
 * 用于应用层把 Repository 返回的分页列表映射为出参 DTO，禁止在内存中重新分页。
 *
 * @author hwyz_leo
 */
public final class PointsPageMapper {

    private PointsPageMapper() {
    }

    /**
     * 映射列表并保留分页信息。
     *
     * @param source 原列表
     * @param mapper 元素转换函数
     * @param <S>    原类型
     * @param <T>    目标类型
     * @return 目标列表（原列表为 Page 时返回 Page）
     */
    public static <S, T> List<T> map(List<S> source, Function<S, T> mapper) {
        if (source instanceof Page<S> page) {
            Page<T> target = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            target.setTotal(page.getTotal());
            source.forEach(item -> target.add(mapper.apply(item)));
            return target;
        }
        return source.stream().map(mapper).toList();
    }
}
