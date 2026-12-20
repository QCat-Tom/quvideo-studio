package com.quvideo.studio.simulation;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 开发期模拟开关的初始配置；运行期修改由 {@link SimulationService} 保存在内存中。
 */
@ConfigurationProperties(prefix = "studio.simulation")
public class SimulationProperties {

    /** 关闭后 /api/dev/** 不注册，生产环境应设为 false */
    private boolean enabled = true;

    private Delays delays = new Delays();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Delays getDelays() {
        return delays;
    }

    public void setDelays(Delays delays) {
        this.delays = delays;
    }

    public static class Delays {

        private long check = 2000;
        private long generate = 6000;
        private long finalize = 2000;

        public long getCheck() {
            return check;
        }

        public void setCheck(long check) {
            this.check = check;
        }

        public long getGenerate() {
            return generate;
        }

        public void setGenerate(long generate) {
            this.generate = generate;
        }

        public long getFinalize() {
            return finalize;
        }

        public void setFinalize(long finalize) {
            this.finalize = finalize;
        }
    }
}
