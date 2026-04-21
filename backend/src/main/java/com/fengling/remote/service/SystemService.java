package com.fengling.remote.service;

import com.fengling.remote.entity.ProcessInfo;
import lombok.extern.slf4j.Slf4j;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HWDiskStore;
import oshi.hardware.NetworkIF;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 系统信息与进程管理服务（使用 OSHI）
 */
@Slf4j
@Service
public class SystemService {

    private final SystemInfo si = new SystemInfo();
    private long[] prevTicks = null;

    /**
     * 获取系统总内存
     */
    public long getTotalMemory() {
        return si.getHardware().getMemory().getTotal();
    }

    /**
     * 获取系统资源信息
     */
    public com.fengling.remote.entity.AppSystemInfo getSystemInfo() {
        com.fengling.remote.entity.AppSystemInfo info = new com.fengling.remote.entity.AppSystemInfo();

        // CPU
        CentralProcessor cpu = si.getHardware().getProcessor();
        if (prevTicks == null) {
            prevTicks = cpu.getSystemCpuLoadTicks();
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
        }
        long[] ticks = cpu.getSystemCpuLoadTicks();
        double cpuLoad = cpu.getSystemCpuLoadBetweenTicks(prevTicks) * 100;
        prevTicks = ticks;
        info.setCpuUsage(Math.round(cpuLoad * 100.0) / 100.0);
        info.setCpuCores(cpu.getLogicalProcessorCount());
        info.setCpuName(cpu.getProcessorIdentifier().getName());

        // 内存
        GlobalMemory memory = si.getHardware().getMemory();
        info.setTotalMemory(memory.getTotal());
        info.setUsedMemory(memory.getTotal() - memory.getAvailable());
        info.setFreeMemory(memory.getAvailable());
        double memUsage = (double)(memory.getTotal() - memory.getAvailable()) / memory.getTotal() * 100;
        info.setMemoryUsage(Math.round(memUsage * 100.0) / 100.0);

        // 系统
        OperatingSystem os = si.getOperatingSystem();
        info.setOsName(os.getFamily());
        info.setOsVersion(os.getVersionInfo().getVersion());
        info.setHostName(si.getOperatingSystem().getNetworkParams().getHostName());
        info.setUptime(os.getSystemUptime());

        // 磁盘（汇总所有磁盘）
        List<HWDiskStore> disks = si.getHardware().getDiskStores();
        long totalDisk = 0, readBytes = 0, writeBytes = 0;
        for (HWDiskStore disk : disks) {
            totalDisk += disk.getSize();
        }
        // 使用文件系统获取更准确的磁盘使用情况
        long[] fsTotal = {0}, fsUsable = {0};
        si.getOperatingSystem().getFileSystem().getFileStores().forEach(fs -> {
            fsTotal[0] += fs.getTotalSpace();
            fsUsable[0] += fs.getUsableSpace();
        });
        info.setTotalDisk(fsTotal[0]);
        info.setFreeDisk(fsUsable[0]);
        info.setUsedDisk(fsTotal[0] - fsUsable[0]);
        if (fsTotal[0] > 0) {
            double diskUsage = (double)(fsTotal[0] - fsUsable[0]) / fsTotal[0] * 100;
            info.setDiskUsage(Math.round(diskUsage * 100.0) / 100.0);
        }

        // 网络
        long sent = 0, recv = 0;
        for (NetworkIF net : si.getHardware().getNetworkIFs()) {
            net.updateAttributes();
            sent += net.getBytesSent();
            recv += net.getBytesRecv();
        }
        info.setNetworkBytesSent(sent);
        info.setNetworkBytesRecv(recv);

        return info;
    }

    /**
     * 获取进程列表
     *
     * @param sortBy 排序字段: cpu, memory, pid, name
     * @param keyword 名称关键字过滤（可为空）
     */
    public List<com.fengling.remote.entity.ProcessInfo> getProcessList(String sortBy, String keyword) {
        OperatingSystem os = si.getOperatingSystem();
        GlobalMemory memory = si.getHardware().getMemory();
        long totalMem = memory.getTotal();

        List<OSProcess> processes = os.getProcesses();

        List<com.fengling.remote.entity.ProcessInfo> result = processes.stream()
                .filter(p -> {
                    if (keyword != null && !keyword.isBlank()) {
                        return p.getName().toLowerCase().contains(keyword.toLowerCase());
                    }
                    return true;
                })
                .map(p -> {
                    com.fengling.remote.entity.ProcessInfo info = new com.fengling.remote.entity.ProcessInfo();
                    info.setPid(p.getProcessID());
                    info.setName(p.getName());
                    info.setCpuPercent(Math.round(p.getProcessCpuLoadCumulative() * 100 * 100.0) / 100.0);
                    info.setMemoryBytes(p.getResidentSetSize());
                    double memPct = totalMem > 0 ? (double) p.getResidentSetSize() / totalMem * 100 : 0;
                    info.setMemoryPercent(Math.round(memPct * 100.0) / 100.0);
                    info.setState(p.getState().name());
                    info.setStartTime(p.getStartTime());
                    info.setPath(p.getPath());
                    info.setUser(p.getUser());
                    info.setThreadCount(p.getThreadCount());
                    return info;
                })
                .collect(Collectors.toList());

        // 排序
        Comparator<com.fengling.remote.entity.ProcessInfo> comparator = switch (sortBy == null ? "cpu" : sortBy) {
            case "memory" -> Comparator.comparingDouble(com.fengling.remote.entity.ProcessInfo::getMemoryPercent).reversed();
            case "pid" -> Comparator.comparingInt(com.fengling.remote.entity.ProcessInfo::getPid);
            case "name" -> Comparator.comparing(com.fengling.remote.entity.ProcessInfo::getName);
            default -> Comparator.comparingDouble(com.fengling.remote.entity.ProcessInfo::getCpuPercent).reversed();
        };

        result.sort(comparator);
        return result;
    }

    /**
     * 结束进程
     *
     * @param pid 进程 ID
     * @return 是否成功
     */
    public boolean killProcess(int pid) {
        OperatingSystem os = si.getOperatingSystem();
        OSProcess process = os.getProcess(pid);
        if (process == null) {
            throw new RuntimeException("进程不存在: PID=" + pid);
        }
        log.warn("正在结束进程: PID={}, Name={}", pid, process.getName());
        try {
            ProcessBuilder pb;
            String osName = System.getProperty("os.name", "").toLowerCase();
            if (osName.contains("win")) {
                pb = new ProcessBuilder("taskkill", "/pid", String.valueOf(pid), "/f");
            } else {
                pb = new ProcessBuilder("kill", "-9", String.valueOf(pid));
            }
            pb.redirectErrorStream(true);
            Process p = pb.start();
            int exitCode = p.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            log.error("结束进程失败: PID={}", pid, e);
            return false;
        }
    }
}
