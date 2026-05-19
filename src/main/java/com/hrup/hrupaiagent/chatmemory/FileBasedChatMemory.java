package com.hrup.hrupaiagent.chatmemory;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import lombok.extern.slf4j.Slf4j;
import org.objenesis.strategy.StdInstantiatorStrategy;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Slf4j
public class FileBasedChatMemory implements ChatMemory {

    private final String BASE_DIR;
    private static final Kryo kryo = new Kryo();

    static {
        kryo.setRegistrationRequired(false);
        kryo.setInstantiatorStrategy(new StdInstantiatorStrategy());
    }

    public FileBasedChatMemory(String dir) {
        this.BASE_DIR = dir;
        File baseDir = new File(dir);
        if (!baseDir.exists()) {
            baseDir.mkdirs();
        }
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        List<Message> conversationMessages = getOrCreateConversation(conversationId);
        conversationMessages.addAll(messages);
        saveConversation(conversationId, conversationMessages);
        log.debug("会话 [{}] 新增 {} 条消息，当前共 {} 条",
                conversationId, messages.size(), conversationMessages.size());
    }

    @Override
    public List<Message> get(String conversationId) {
        List<Message> messages = getOrCreateConversation(conversationId);
        log.debug("获取会话 [{}] 的 {} 条消息", conversationId, messages.size());
        return messages;
    }


    @Override
    public void clear(String conversationId) {
        File file = getConversationFile(conversationId);
        if (file.exists() && file.delete()) {
            log.info("已清除会话 [{}] 的历史记录", conversationId);
        } else if (!file.exists()) {
            log.warn("会话 [{}] 不存在", conversationId);
        } else {
            log.error("删除会话 [{}] 文件失败", conversationId);
        }
    }

    private List<Message> getOrCreateConversation(String conversationId) {
        File file = getConversationFile(conversationId);
        if (!file.exists()) {
            log.debug("会话 [{}] 不存在，创建新会话", conversationId);
            return new ArrayList<>();
        }

        try (Input input = new Input(new FileInputStream(file))) {
            List<Message> messages = kryo.readObject(input, ArrayList.class);
            log.debug("读取会话 [{}] 的 {} 条消息", conversationId, messages.size());
            return messages;
        } catch (IOException e) {
            log.error("读取会话 [{}] 失败，返回空列表", conversationId, e);
            return new ArrayList<>();
        }
    }

    private void saveConversation(String conversationId, List<Message> messages) {
        File file = getConversationFile(conversationId);
        try (Output output = new Output(new FileOutputStream(file))) {
            kryo.writeObject(output, messages);
            log.debug("保存会话 [{}] 的 {} 条消息到文件: {}",
                    conversationId, messages.size(), file.getAbsolutePath());
        } catch (IOException e) {
            log.error("保存会话 [{}] 失败", conversationId, e);
            throw new RuntimeException("保存会话消息失败", e);
        }
    }

    private File getConversationFile(String conversationId) {
        return new File(BASE_DIR, conversationId + ".kryo");
    }
}
