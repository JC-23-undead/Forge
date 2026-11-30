import express from "express";
import cors from "cors";
import dotenv from "dotenv";

dotenv.config();

const app = express();
const PORT = process.env.PORT || 3000;
const GEMINI_API_KEY = process.env.GEMINI_API_KEY;
const GEMINI_MODEL = process.env.GEMINI_MODEL || "gemini-3.8-flash";

app.use(cors({
  origin: process.env.ALLOWED_ORIGIN
    ? process.env.ALLOWED_ORIGIN.split(",").map((value) => value.trim())
    : true
}));
app.use(express.json({ limit: "8mb" }));

app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    service: "FORGE AI Backend",
    model: GEMINI_MODEL
  });
});

function safeString(value, maxLength = 4000) {
  return typeof value === "string" ? value.slice(0, maxLength) : "";
}

function safeObject(value) {
  return value && typeof value === "object" && !Array.isArray(value) ? value : {};
}

function extractJson(text) {
  const cleaned = String(text || "")
    .replace(/^```(?:json)?\s*/i, "")
    .replace(/\s*```$/, "")
    .trim();

  try {
    return JSON.parse(cleaned);
  } catch {
    const first = cleaned.indexOf("{");
    const last = cleaned.lastIndexOf("}");
    if (first >= 0 && last > first) {
      return JSON.parse(cleaned.slice(first, last + 1));
    }
    throw new Error("La IA no devolvió un JSON válido.");
  }
}

const GEMINI_MAX_ATTEMPTS = 4;
const GEMINI_RETRYABLE_STATUS = new Set([408, 429, 500, 502, 503, 504]);

function wait(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

async function callGemini(payload) {
  if (!GEMINI_API_KEY) {
    throw new Error("Falta configurar GEMINI_API_KEY en el archivo .env.");
  }

  const url = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(GEMINI_MODEL)}:generateContent?key=${encodeURIComponent(GEMINI_API_KEY)}`;
  let lastError;

  for (let attempt = 1; attempt <= GEMINI_MAX_ATTEMPTS; attempt++) {
    let response;
    try {
      response = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
        signal: AbortSignal.timeout(90000)
      });
    } catch (error) {
      lastError = new Error(`No se pudo conectar con Gemini: ${error.message}`);
      if (attempt === GEMINI_MAX_ATTEMPTS) break;
      const delay = Math.min(1500 * (2 ** (attempt - 1)), 10000);
      console.warn(`Gemini: fallo de conexión. Reintento ${attempt}/${GEMINI_MAX_ATTEMPTS - 1} en ${delay} ms.`);
      await wait(delay);
      continue;
    }

    const raw = await response.text();
    let data = {};
    try {
      data = raw ? JSON.parse(raw) : {};
    } catch {
      data = {};
    }

    if (response.ok) return data;

    const apiMessage = data?.error?.message || `Gemini respondió con HTTP ${response.status}`;
    lastError = new Error(apiMessage);

    if (!GEMINI_RETRYABLE_STATUS.has(response.status) || attempt === GEMINI_MAX_ATTEMPTS) {
      break;
    }

    const retryAfterHeader = Number(response.headers.get("retry-after"));
    const retryAfterMs = Number.isFinite(retryAfterHeader) && retryAfterHeader > 0
      ? retryAfterHeader * 1000
      : 0;
    const backoffMs = Math.min(1500 * (2 ** (attempt - 1)), 10000);
    const delay = Math.min(Math.max(backoffMs, retryAfterMs), 20000);
    console.warn(`Gemini HTTP ${response.status}. Reintento ${attempt}/${GEMINI_MAX_ATTEMPTS - 1} en ${delay} ms.`);
    await wait(delay);
  }

  const finalError = new Error(lastError?.message || "Gemini no está disponible en este momento.");
  finalError.status = 503;
  throw finalError;
}

async function askGemini({ system, prompt, json = false }) {
  const generationConfig = { maxOutputTokens: 4096 };
  if (json) generationConfig.responseMimeType = "application/json";

  const data = await callGemini({
    systemInstruction: { parts: [{ text: system }] },
    contents: [{ role: "user", parts: [{ text: prompt }] }],
    generationConfig
  });

  const output = data?.candidates?.[0]?.content?.parts
    ?.map((part) => part.text || "")
    .join("")
    .trim();

  if (!output) {
    const reason = data?.promptFeedback?.blockReason;
    throw new Error(reason
      ? `Gemini no generó la respuesta. Motivo: ${reason}`
      : "Gemini devolvió una respuesta vacía.");
  }
  return output;
}

app.post("/api/coach", async (req, res) => {
  try {
    const body = safeObject(req.body);
    const message = safeString(body.message, 2000);
    const context = safeObject(body.context);

    if (!message.trim()) {
      return res.status(400).json({ error: "Escribe una pregunta para el entrenador." });
    }

    const system = `Eres FORGE Coach, un entrenador personal y asesor de nutrición prudente.
Responde en español, de forma clara, concreta y motivadora, sin exageraciones.
Adapta tus recomendaciones al equipo, presupuesto, experiencia y objetivo que aparezcan en el contexto.
No inventes datos, precios, diagnósticos ni resultados. Si falta información importante, pregunta.
Prioriza técnica, progresión gradual, recuperación y hábitos sostenibles.
No recomiendes entrenar con dolor agudo ni llevar todos los ejercicios al fallo.`;

    const prompt = `CONTEXTO DEL USUARIO:\n${JSON.stringify(context).slice(0, 14000)}\n\nPREGUNTA:\n${message}`;

    const answer = await askGemini({ system, prompt });
    return res.json({ answer });
  } catch (error) {
    console.error("Error /api/coach:", error);
    return res.status(error.status || 500).json({ error: error.message || "No se pudo consultar al entrenador." });
  }
});

app.post("/api/analyze-food", async (req, res) => {
  try {
    const body = safeObject(req.body);
    const imageBase64 = safeString(body.image || body.imageBase64, 7_500_000);
    const mimeType = safeString(body.mimeType, 80) || "image/jpeg";

    if (!imageBase64) {
      return res.status(400).json({ error: "No se recibió la imagen del alimento." });
    }

    const cleanBase64 = imageBase64.replace(/^data:image\/[^;]+;base64,/, "");
    const system = `Analiza fotografías de comida para una aplicación de nutrición.
Devuelve SOLO JSON válido con estas claves:
foodName (string), estimatedGrams (number), calories (number), protein (number),
carbs (number), fat (number), meal (string), confidence (number entre 0 y 1),
items (array de objetos con name, grams, calories, protein, carbs y fat),
notes (string).
Estima porciones con prudencia. No afirmes exactitud: aclara en notes que son estimaciones visuales.
Si no puedes identificar el alimento, indícalo y usa confianza baja.`;

    const data = await callGemini({
      systemInstruction: { parts: [{ text: system }] },
      contents: [{
        role: "user",
        parts: [
          { text: "Analiza esta comida y estima sus valores nutricionales." },
          { inlineData: { mimeType, data: cleanBase64 } }
        ]
      }],
      generationConfig: {
        maxOutputTokens: 2048,
        responseMimeType: "application/json"
      }
    });

    const output = data?.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();

    const result = extractJson(output);
    return res.json(result);
  } catch (error) {
    console.error("Error /api/analyze-food:", error);
    return res.status(error.status || 500).json({ error: error.message || "No se pudo analizar la comida." });
  }
});


app.post("/api/analyze-supplement", async (req, res) => {
  try {
    const body = safeObject(req.body);
    const imageBase64 = safeString(body.image || body.imageBase64, 7_500_000);
    const mimeType = safeString(body.mimeType, 80) || "image/jpeg";
    if (!imageBase64) return res.status(400).json({ error: "No se recibió la fotografía del suplemento." });
    const cleanBase64 = imageBase64.replace(/^data:image\/[^;]+;base64,/, "");
    const system = `Eres un lector prudente de etiquetas de suplementos. Examina la fotografía y devuelve SOLO JSON válido con productName, brand, servingSize, ingredients, directions, warnings, confidence (0 a 1) y notes. Transcribe solo lo que sea legible. No inventes dosis, beneficios, certificaciones ni seguridad. Distingue texto visible de inferencias; si algo no se ve, indícalo. No recomiendes iniciar ni modificar tratamientos. Responde en español.`;
    const data = await callGemini({
      systemInstruction: { parts: [{ text: system }] },
      contents: [{ role: "user", parts: [
        { text: "Lee esta etiqueta de suplemento. Identifica el producto y transcribe únicamente la información que puedas verificar visualmente." },
        { inlineData: { mimeType, data: cleanBase64 } }
      ] }],
      generationConfig: { maxOutputTokens: 1800, responseMimeType: "application/json" }
    });
    const output = data?.candidates?.[0]?.content?.parts?.map(part => part.text || "").join("").trim();
    return res.json(extractJson(output));
  } catch (error) {
    console.error("Error /api/analyze-supplement:", error);
    return res.status(error.status || 500).json({ error: error.message || "No se pudo analizar el suplemento." });
  }
});

app.post("/api/forge-system", async (req, res) => {
  try {
    const body = safeObject(req.body);
    const mode = safeString(body.mode, 30);
    const context = safeObject(body.context);

    if (!["missions", "training"].includes(mode)) {
      return res.status(400).json({
        error: 'El campo "mode" debe ser "missions" o "training".'
      });
    }

    const contextText = JSON.stringify(context).slice(0, 16000);

    if (mode === "missions") {
      const system = `Eres el SISTEMA de FORGE, una interfaz de progresión inspirada en RPG.
Diseña misiones personalizadas, alcanzables y seguras según el perfil real del usuario.
Responde SOLO JSON válido con esta estructura:
{
  "daily": [{"id":"...","title":"...","description":"...","category":"training|nutrition|recovery|habit","target":1,"rewardXP":10}],
  "weekly": [{"id":"...","title":"...","description":"...","category":"training|nutrition|recovery|habit","target":1,"rewardXP":40}],
  "special": [{"id":"...","title":"...","description":"...","category":"training|nutrition|recovery|habit","target":1,"rewardXP":80}],
  "systemMessage":"..."
}
Incluye exactamente 3 misiones diarias, 2 semanales y 1 especial.
XP: diaria 5-20, semanal 25-70, especial 50-120.
Varía entrenamiento, nutrición, recuperación y hábitos. No ordenes entrenar todos los días.
No fomentes dietas extremas, deshidratación, dolor ni sobreentrenamiento.
Los objetivos deben poder medirse y completarse.`;

      const prompt = `Crea las misiones para este usuario:\n${contextText}`;
      const output = await askGemini({ system, prompt, json: true });
      const result = extractJson(output);

      const clampMissions = (items, count, minXP, maxXP) => {
        if (!Array.isArray(items)) return [];
        return items.slice(0, count).map((item, index) => {
          const mission = safeObject(item);
          const xp = Number(mission.rewardXP);
          return {
            id: safeString(mission.id, 80) || `${mode}-${Date.now()}-${index}`,
            title: safeString(mission.title, 100) || "Misión FORGE",
            description: safeString(mission.description, 300),
            category: ["training", "nutrition", "recovery", "habit"].includes(mission.category)
              ? mission.category : "habit",
            target: Math.max(1, Math.min(100, Number(mission.target) || 1)),
            rewardXP: Math.max(minXP, Math.min(maxXP, Number.isFinite(xp) ? xp : minXP))
          };
        });
      };

      return res.json({
        daily: clampMissions(result.daily, 3, 5, 20),
        weekly: clampMissions(result.weekly, 2, 25, 70),
        special: clampMissions(result.special, 1, 50, 120),
        systemMessage: safeString(result.systemMessage, 300)
      });
    }

    const system = `Eres FORGE System, un especialista en hipertrofia para entrenamiento en casa.
Analiza el perfil, equipo, limitaciones y registros recientes. Propón una sesión exigente pero segura dentro de una planificación semanal coherente. Si dispone de 4 días, prioriza torso/piernas dos veces por semana; si dispone de 5, usa cuatro sesiones principales (torso A, piernas A, torso B, piernas B) y un quinto día accesorio opcional. Incluye descanso entre estímulos del mismo grupo muscular.
Responde SOLO JSON válido con esta estructura:
{
  "systemMessage":"...",
  "focus":"...",
  "adjustments":["..."],
  "sessionTemplate":[{
    "exercise":"...",
    "sets":3,
    "repRange":"8-12",
    "restSeconds":90,
    "tempo":"3-1-1",
    "effort":"1-2 RIR",
    "technique":"...",
    "progressionRule":"..."
  }],
  "recoveryNote":"..."
}
No inventes equipo ni cargas. Si no conoces el peso disponible, no asignes uno.
Usa normalmente 2-4 series por ejercicio y rangos adecuados al movimiento.
Busca terminar la mayoría de series con 1-3 repeticiones en reserva (RIR).
El fallo muscular solo debe sugerirse de forma selectiva en ejercicios estables y seguros;
nunca recomiendes fallo en movimientos técnicamente riesgosos.
Usa variantes unilaterales, pausas, tempo controlado o mayor recorrido cuando el peso sea limitado.
Para hipertrofia, orienta el volumen semanal inicial aproximadamente a 8-14 series efectivas por grupo muscular, ajustando por experiencia y recuperación; no concentres todo en una sola sesión. No aumentes volumen sin justificación. Respeta días de descanso, dolor y limitaciones.
Aclara que la propuesta es orientativa y que la técnica tiene prioridad.`;

    const prompt = `Evalúa y adapta el entrenamiento de este usuario:\n${contextText}`;
    const output = await askGemini({ system, prompt, json: true });
    const result = extractJson(output);

    const sessionTemplate = Array.isArray(result.sessionTemplate)
      ? result.sessionTemplate.slice(0, 12).map((item) => {
          const exercise = safeObject(item);
          return {
            exercise: safeString(exercise.exercise, 100),
            sets: Math.max(1, Math.min(5, Number(exercise.sets) || 3)),
            repRange: safeString(exercise.repRange, 30) || "8-12",
            restSeconds: Math.max(30, Math.min(300, Number(exercise.restSeconds) || 90)),
            tempo: safeString(exercise.tempo, 30) || "controlado",
            effort: safeString(exercise.effort, 40) || "1-3 RIR",
            technique: safeString(exercise.technique, 300),
            progressionRule: safeString(exercise.progressionRule, 300)
          };
        })
      : [];

    return res.json({
      systemMessage: safeString(result.systemMessage, 500),
      focus: safeString(result.focus, 200),
      adjustments: Array.isArray(result.adjustments)
        ? result.adjustments.slice(0, 8).map((item) => safeString(item, 250))
        : [],
      sessionTemplate,
      recoveryNote: safeString(result.recoveryNote, 400)
    });
  } catch (error) {
    console.error("Error /api/forge-system:", error);
    return res.status(error.status || 500).json({ error: error.message || "No se pudo ejecutar FORGE System." });
  }
});

app.listen(PORT, () => {
  console.log(`FORGE AI Backend activo en el puerto ${PORT}`);
  console.log(`Modelo Gemini: ${GEMINI_MODEL}`);
  console.log(`Reintentos automáticos ante saturación: ${GEMINI_MAX_ATTEMPTS - 1}`);
});
