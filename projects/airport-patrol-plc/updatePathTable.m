function updatePathTable(tableHandle, segments)
%UPDATEPATHTABLE 更新巡检路径数据表格
    n = numel(segments);
    if n == 0
        tableHandle.Data = cell(0, 7);
        return;
    end

    data = cell(n, 7);
    for i = 1:n
        data{i, 1} = i;
        data{i, 2} = segments(i).fromName;
        data{i, 3} = segments(i).toName;
        data{i, 4} = sprintf('%.2f', segments(i).length);
        data{i, 5} = sprintf('%.2f', segments(i).time);
        data{i, 6} = segments(i).nodeCount;
        data{i, 7} = segments(i).status;
    end
    tableHandle.Data = data;
end
