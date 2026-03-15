package exmpl.test;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.JsonValue;
import com.openai.models.ChatModel;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import com.openai.models.chat.completions.ChatCompletionFunctionTool;
import com.openai.models.chat.completions.ChatCompletionMessageFunctionToolCall;
import com.openai.models.chat.completions.ChatCompletionSystemMessageParam;
import com.openai.models.chat.completions.ChatCompletionToolMessageParam;
import io.github.cdimascio.dotenv.Dotenv;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {

    private static final ChatModel MODEL = ChatModel.GPT_4_1_MINI;
    private static final double TEMPERATURE = 0.2;

    public static void main(String[] args) {
        var apiKey = loadApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            System.out.println("Error: OPENAI_API_KEY not found in .env");
            return;
        }

        var client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .build();

        var paramsBuilder = ChatCompletionCreateParams.builder()
                .model(MODEL)
                .temperature(TEMPERATURE)
                .addTool(buildTimeTool());

        paramsBuilder.addMessage(
                ChatCompletionSystemMessageParam.builder()
                        .content(
                                "You are a helpful terminal chatbot. " +
                                        "If the user asks about the current time, call the get_current_time tool. " +
                                        "For other questions, answer normally."
                        )
                        .build()
        );

        var scanner = new Scanner(System.in);
        System.out.println("Chat started. Type 'exit' to quit.");

        while (true) {
            System.out.print("You: ");

            if (!scanner.hasNextLine()) {
                System.out.println();
                System.out.println("Input stream closed. Exiting...");
                break;
            }

            var userInput = scanner.nextLine();

            var command = userInput
                    .replaceAll("\\p{Cntrl}", "")
                    .trim()
                    .toLowerCase();

            if (command.equals("exit")
                    || command.equals("quit")
                    || command.equals("q")
                    || command.equals("выход")
                    || command.endsWith("exit")
                    || command.endsWith("выход")) {
                System.out.println("Bye!");
                break;
            }

            if (command.isBlank()) {
                continue;
            }

            paramsBuilder.addUserMessage(userInput);

            try {
                chatOnce(client, paramsBuilder);
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static String loadApiKey() {
        var dotenv = Dotenv.configure().ignoreIfMissing().load();
        return dotenv.get("OPENAI_API_KEY");
    }

    private static ChatCompletionFunctionTool buildTimeTool() {
        return ChatCompletionFunctionTool.builder()
                .function(
                        FunctionDefinition.builder()
                                .name("get_current_time")
                                .description("Returns the current local system time")
                                .parameters(
                                        FunctionParameters.builder()
                                                .putAdditionalProperty("type", JsonValue.from("object"))
                                                .putAdditionalProperty("properties", JsonValue.from(Map.of()))
                                                .putAdditionalProperty("required", JsonValue.from(List.of()))
                                                .putAdditionalProperty("additionalProperties", JsonValue.from(false))
                                                .build()
                                )
                                .build()
                )
                .build();
    }

    private static void chatOnce(
            OpenAIClient client,
            ChatCompletionCreateParams.Builder paramsBuilder
    ) {
        var firstResponse = client.chat().completions().create(paramsBuilder.build());
        var assistantMessage = firstResponse.choices().getFirst().message();

        paramsBuilder.addMessage(assistantMessage);

        if (assistantMessage.toolCalls().isEmpty() || assistantMessage.toolCalls().get().isEmpty()) {
            var content = assistantMessage.content().orElse("(empty)");
            System.out.print("Bot: ");
            printSlowly(content);
            return;
        }

        for (var toolCall : assistantMessage.toolCalls().get()) {
            var function = toolCall.asFunction().function();
            var result = callFunction(function);

            paramsBuilder.addMessage(
                    ChatCompletionToolMessageParam.builder()
                            .toolCallId(toolCall.asFunction().id())
                            .content(result)
                            .build()
            );
        }

        var secondResponse = client.chat().completions().create(paramsBuilder.build());
        var finalMessage = secondResponse.choices().getFirst().message();

        paramsBuilder.addMessage(finalMessage);

        var finalContent = finalMessage.content().orElse("(empty)");
        System.out.print("Bot: ");
        printSlowly(finalContent);
    }

    private static String callFunction(ChatCompletionMessageFunctionToolCall.Function function) {

        var functionName = function.name();

        System.out.println("[tool] " + functionName + "()");

        if (!"get_current_time".equals(functionName)) {
            throw new IllegalArgumentException("Unknown function: " + functionName);
        }

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private static void printSlowly(String text) {
        for (char c : text.toCharArray()) {
            System.out.print(c);
            try {
                Thread.sleep(15);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        System.out.println();
    }
}