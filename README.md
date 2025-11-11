# Pravochat Server

Kotlin/Ktor server for a legal chatbot with OpenAI and Firebase Firestore integration.

## Requirements

- Java 11 or higher
- Gradle 7.x or higher

## Setup

### 1. Environment Variables

Create a file with environment variables or set them in your system:

**Option 1:** Create `.env.openai` file in the project root:
```bash
OPENAI_API_KEY=your_openai_api_key_here
```

**Option 2:** Export environment variable:
```bash
export OPENAI_API_KEY=your_openai_api_key_here
```

### 2. Firebase/Firestore Configuration

To work with Firebase Firestore, you need to:

1. Create a project in [Firebase Console](https://console.firebase.google.com/)
2. Create a service account and download the JSON key
3. Place the key file in the project root with the name `pravochat-key.json`
4. Configure the Google Cloud environment variable:

```bash
export GOOGLE_APPLICATION_CREDENTIALS="./pravochat-key.json"
```

**⚠️ IMPORTANT:** The `pravochat-key.json` file contains sensitive information and should not be committed to git. It's already added to `.gitignore`.

### 3. Firestore Structure

The server expects the following collections in Firestore:
- `models` - OpenAI model configuration
- `prompts` - system prompts for the chatbot
- `titles` - (optional) title storage

## Running

### Local Development

```bash
./gradlew run
```

The server will start on `http://localhost:8081`

### Build

```bash
./gradlew build
```

### Creating Executable JAR

```bash
./gradlew shadowJar
```

The result will be in `build/libs/pravochat-server-1.0-SNAPSHOT-all.jar`

## API Endpoints

### GET /text
Returns static text (for testing purposes).

**Response:**
```
ИИ - юридический консультант
```

### GET /openai/chat
Send a message to the OpenAI chat.

**Query Parameters:**
- `id` (required) - chat session identifier
- `text` (required) - user message text

**Example:**
```bash
curl "http://localhost:8081/openai/chat?id=session123&text=What documents are needed to register an LLC?"
```

**Success Response (200):**
```json
[
  {
    "isUser": true,
    "text": "What documents are needed to register an LLC?"
  },
  {
    "isUser": false,
    "text": "To register an LLC, you will need the following documents..."
  }
]
```

**Errors:**
- `400 Bad Request` - missing required parameter
- `503 Service Unavailable` - error when calling OpenAI API

## CORS

The server is configured with CORS support:
- All domains are allowed (`anyHost()`)
- Main HTTP methods are supported (GET, POST, PUT, DELETE, OPTIONS, PATCH)
- Credentials are allowed (cookies, authorization headers)

**⚠️ For production** it's recommended to replace `anyHost()` with specific domains.

## Technologies

- **Kotlin** - programming language
- **Ktor** - web framework
- **OpenAI API** - integration with GPT models
- **Firebase Firestore** - database
- **Gradle** - build system

## License

MIT

