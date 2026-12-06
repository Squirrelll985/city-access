function [fullPath, pathSteps, success, info] = build_full_path_steps(mapGrid, path)
%BUILD_FULL_PATH_STEPS 将优化后的关键点路径展开为逐步四邻域移动序列
%   pathSteps: 相邻栅格逐步路径，用于仿真与精确长度计算

    fullPath = [];
    pathSteps = [];
    success = true;
    info = struct('message', '路径展开成功');

    if isempty(path) || size(path, 1) < 2
        success = false;
        info.message = '路径为空';
        return;
    end

    for i = 1:size(path, 1) - 1
        [segPath, segOk, segInfo] = astar_path_plan(mapGrid, path(i, :), path(i + 1, :), true);
        if ~segOk
            success = false;
            info.message = segInfo.message;
            return;
        end
        if isempty(fullPath)
            fullPath = segPath;
        else
            fullPath = [fullPath; segPath(2:end, :)]; %#ok<AGROW>
        end
    end

    pathSteps = fullPath;
end
