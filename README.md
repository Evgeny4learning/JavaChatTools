# Java Chat with Function Calling
Terminal chatbot written in Java that uses the OpenAI API and can call a local tool.

## Features
- Interactive terminal chat
- Function / tool calling via OpenAI
- Tool implemented: `get_current_time`
- Gradle build
- API key stored in `.env`

## Requirements
- Java 21
- Gradle
- OpenAI API key

## Setup
Create a `.env` file in the project root:
OPENAI_API_KEY=your_api_key_here

## Build and Run
Open terminal and copy-paste 

./gradlew clean installDist                                          
./build/install/JavaChatTools/bin/JavaChatTools

## Example
Chat started. Type 'exit' to quit.
You: what time is it?
[tool] get_current_time()
Bot: The current local time is 2026-03-16 10:42:11.

% of total code contribution
AI 60%
Me 40%