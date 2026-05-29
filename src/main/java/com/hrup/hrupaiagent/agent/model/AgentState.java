package com.hrup.hrupaiagent.agent.model;

public enum AgentState {
    /**
     * 待处理状态
     */
   IDLE,
    /**
     * 运行中状态
     */
   RUNNING,
    /**
     * 错误状态
     */
   ERROR,
    /**
     * 结束状态
     */
   FINISHED

}
