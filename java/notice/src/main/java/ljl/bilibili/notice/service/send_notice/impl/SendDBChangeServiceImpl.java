package ljl.bilibili.notice.service.send_notice.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ljl.bilibili.notice.service.send_notice.SendDBChangeService;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendCallback;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
/**
 *发送数据同步消息
 */
@Service
@Slf4j
public class SendDBChangeServiceImpl implements SendDBChangeService {
    @Resource
    private RocketMQTemplate rocketMQTemplate;

    @Resource
    ObjectMapper objectMapper;
    String topic = "mysqlToEs";
@Override
    public void sendDBChangeNotice(Map<String, Object> map) throws JsonProcessingException {
        String jsonMessage = objectMapper.writeValueAsString(map) ;
        // 使用RocketMQ异步发送消息
        rocketMQTemplate.asyncSend(topic, jsonMessage, new SendCallback() {
            // 当消息成功发送时记录日志
            @Override
            public void onSuccess(SendResult sendResult) {
                log.info("Rocket发射成功") ;
            }

            // 当发送过程中出现异常时记录错误日志
            @Override
            public void onException(Throwable e) {
                log.error("坠机： " + e.getMessage()) ;
            }
        });
    }

}
