package com.dobby.domain.repair.service;

import com.dobby.domain.repair.dto.MessageResponse;
import com.dobby.domain.repair.entity.RepairBid;
import com.dobby.domain.repair.entity.RepairMessage;
import com.dobby.domain.repair.event.RepairEvents;
import com.dobby.domain.repair.repository.RepairMessageRepository;
import com.dobby.domain.user.User;
import com.dobby.global.exception.BusinessException;
import com.dobby.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 견적별 1:1 메시지 (세입자 ↔ 견적 낸 업체).
 * 1차 구현은 REST + 폴링(afterId). 실시간이 필요하면 나중에 WebSocket(STOMP)으로 교체.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairMessageService {

    private final RepairMessageRepository messageRepository;
    private final RepairBidService bidService;
    private final RepairUserReader userReader;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public MessageResponse send(Long userId, Long bidId, String content) {
        RepairBid bid = findParticipatingBid(userId, bidId);
        if (!bid.isConversationOpen()) throw new BusinessException(ErrorCode.CONVERSATION_CLOSED);

        User sender = userReader.get(userId);
        RepairMessage message = messageRepository.save(new RepairMessage(bid, sender, content));

        Long receiverId = bid.isOwnedBy(userId)
                ? bid.getRequest().getRequester().getId()
                : bid.getCompany().getId();
        eventPublisher.publishEvent(new RepairEvents.MessageSent(bidId, receiverId));

        return MessageResponse.of(message, userId);
    }

    public List<MessageResponse> getMessages(Long userId, Long bidId, Long afterId) {
        findParticipatingBid(userId, bidId);
        long after = afterId == null ? 0L : afterId;
        return messageRepository.findByBidIdAfter(bidId, after).stream()
                .map(m -> MessageResponse.of(m, userId))
                .toList();
    }

    private RepairBid findParticipatingBid(Long userId, Long bidId) {
        RepairBid bid = bidService.findBid(bidId);
        boolean participant = bid.isOwnedBy(userId) || bid.getRequest().isOwnedBy(userId);
        if (!participant) throw new BusinessException(ErrorCode.FORBIDDEN);
        return bid;
    }
}
