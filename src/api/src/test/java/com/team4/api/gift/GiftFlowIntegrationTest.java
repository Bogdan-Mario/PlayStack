package com.team4.api.gift;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team4.api.game.GameRepository;
import com.team4.api.item.ItemRepository;
import com.team4.api.model.Game;
import com.team4.api.model.Item;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GiftFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ItemRepository itemRepository;

    private String senderToken;
    private String receiverToken;
    private String senderId;
    private String receiverId;
    private Item item;

    @BeforeEach
    void setUp() throws Exception {
        senderToken = register("gift_sender", "gift_sender@example.com");
        receiverToken = register("gift_receiver", "gift_receiver@example.com");
        senderId = profileId(senderToken);
        receiverId = profileId(receiverToken);

        Game game = gameRepository.save(new Game("Chess", "1.0.0"));
        item = itemRepository.save(new Item("Golden Pawn", game));

        // sender acquires one unit so they have something to gift
        mockMvc.perform(post("/players/me/inventory")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":\"" + item.getId() + "\",\"quantity\":1}"))
                .andExpect(status().isOk());
    }

    private String register(String username, String email) throws Exception {
        String response = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"email\":\"" + email
                                + "\",\"password\":\"S3cur3P@ss\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("accessToken").asText();
    }

    private String profileId(String token) throws Exception {
        String response = mockMvc.perform(get("/players/me").header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    @Test
    void sendsItemGiftAndMovesItemBetweenInventories() throws Exception {
        mockMvc.perform(post("/gifts/send")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":\"" + receiverId + "\",\"type\":\"ITEM\",\"itemId\":\""
                                + item.getId() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderId").value(senderId))
                .andExpect(jsonPath("$.recipientId").value(receiverId))
                .andExpect(jsonPath("$.type").value("ITEM"))
                .andExpect(jsonPath("$.status").value("SENT"));

        // sender's inventory no longer has the item
        mockMvc.perform(get("/players/me/inventory").header("Authorization", "Bearer " + senderToken))
                .andExpect(jsonPath("$.length()").value(0));

        // receiver's inventory now has it
        mockMvc.perform(get("/players/me/inventory").header("Authorization", "Bearer " + receiverToken))
                .andExpect(jsonPath("$[0].quantity").value(1));
    }

    @Test
    void itemGiftWithoutItemIdReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/gifts/send")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":\"" + receiverId + "\",\"type\":\"ITEM\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ITEM_ID_REQUIRED"));
    }

    @Test
    void cannotSendGiftToSelf() throws Exception {
        mockMvc.perform(post("/gifts/send")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":\"" + senderId + "\",\"type\":\"ITEM\",\"itemId\":\""
                                + item.getId() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CANNOT_GIFT_SELF"));
    }

    @Test
    void cannotSendItemNotOwned() throws Exception {
        Item other = itemRepository.save(new Item("Silver Rook", gameRepository.findAll().get(0)));

        mockMvc.perform(post("/gifts/send")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":\"" + receiverId + "\",\"type\":\"ITEM\",\"itemId\":\""
                                + other.getId() + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_ITEM_QUANTITY"));
    }

    @Test
    void unknownReceiverReturnsNotFound() throws Exception {
        mockMvc.perform(post("/gifts/send")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":\"00000000-0000-0000-0000-000000000000\",\"type\":\"ITEM\""
                                + ",\"itemId\":\"" + item.getId() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RECEIVER_NOT_FOUND"));
    }

    @Test
    void listsSentAndReceivedGifts() throws Exception {
        sendGift();

        mockMvc.perform(get("/gifts/sent").header("Authorization", "Bearer " + senderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("SENT"));

        mockMvc.perform(get("/gifts/received").header("Authorization", "Bearer " + receiverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void receiverCanAcceptGift() throws Exception {
        String giftId = sendGift();

        mockMvc.perform(post("/gifts/" + giftId + "/accept")
                        .header("Authorization", "Bearer " + receiverToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    void senderCannotAcceptOwnGift() throws Exception {
        String giftId = sendGift();

        mockMvc.perform(post("/gifts/" + giftId + "/accept")
                        .header("Authorization", "Bearer " + senderToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void acceptingTwiceReturnsConflict() throws Exception {
        String giftId = sendGift();

        mockMvc.perform(post("/gifts/" + giftId + "/accept").header("Authorization", "Bearer " + receiverToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/gifts/" + giftId + "/accept").header("Authorization", "Bearer " + receiverToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GIFT_ALREADY_ACCEPTED"));
    }

    private String sendGift() throws Exception {
        String response = mockMvc.perform(post("/gifts/send")
                        .header("Authorization", "Bearer " + senderToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientId\":\"" + receiverId + "\",\"type\":\"ITEM\",\"itemId\":\""
                                + item.getId() + "\"}"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }
}
