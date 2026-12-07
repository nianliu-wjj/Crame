package io.nianliu.crema.core.event;

import io.nianliu.crema.core.geom.Point;

import java.nio.file.Path;
import java.util.List;

/**
 * 外部文件/文本拖放事件。
 *
 * @param kind     拖放阶段（ENTER/OVER/DROP/LEAVE）
 * @param position 拖放位置（逻辑坐标）
 * @param files    拖入文件列表
 * @param text     拖入纯文本（可选）
 * @author nianliu-jj
 * @since 2026-12-07
 */
public record FileDropEvent(Kind kind, Point position, List<Path> files, String text) {

    public enum Kind { ENTER, OVER, DROP, LEAVE }

    public FileDropEvent {
        files = files != null ? List.copyOf(files) : List.of();
    }
}
