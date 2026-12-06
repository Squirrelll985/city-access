function export_inspection_results(segments, fullPath, metrics, exportDir)
%EXPORT_INSPECTION_RESULTS 导出巡检路径结果到CSV和PNG
%   exportDir: 导出目录，默认 ./results

    if nargin < 4 || isempty(exportDir)
        exportDir = fullfile(pwd, 'results');
    end
    if ~exist(exportDir, 'dir')
        mkdir(exportDir);
    end

    timestamp = datestr(now, 'yyyymmdd_HHMMSS');

    % 导出分段数据 CSV
    csvFile = fullfile(exportDir, ['inspection_data_' timestamp '.csv']);
    fid = fopen(csvFile, 'w', 'n', 'UTF-8');
    fprintf(fid, '序号,起点,终点,路径长度(m),预计时间(s),经过节点数,状态\n');
    for i = 1:numel(segments)
        fprintf(fid, '%d,%s,%s,%.2f,%.2f,%d,%s\n', i, ...
            segments(i).fromName, segments(i).toName, ...
            segments(i).length, segments(i).time, ...
            segments(i).nodeCount, segments(i).status);
    end
    fprintf(fid, '合计,-,-,%.2f,%.2f,%d,完成\n', ...
        metrics.totalLength, metrics.totalTime, metrics.nodeCount);
    fclose(fid);

    % 导出完整路径坐标
    pathFile = fullfile(exportDir, ['full_path_' timestamp '.csv']);
    writematrix(fullPath, pathFile);

    % 导出路径规划结果图
    figFile = fullfile(exportDir, ['path_result_' timestamp '.png']);
    figs = findall(0, 'Type', 'figure', '-and', 'Name', '路径规划结果导出');
    if ~isempty(figs)
        exportgraphics(figs(1), figFile, 'Resolution', 300);
    end

    fprintf('结果已导出至: %s\n', exportDir);
end
