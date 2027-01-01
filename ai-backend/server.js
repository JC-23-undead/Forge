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

app.post("/api/generate-workout", async (req, res) => {
  try {
    const body = safeObject(req.body);
    const profile = safeObject(body.profile);
    const images = Array.isArray(body.images) ? body.images.slice(0, 4) : [];
    const days = Math.max(2, Math.min(5, Number(profile.days) || 3));
    const frequency = Math.max(2, Math.min(3, Number(profile.frequency) || 2));
    const minutes = Math.max(15, Math.min(90, Number(profile.minutes) || 45));
    if (frequency > days) {
      return res.status(400).json({ error: "La frecuencia elegida no es posible con los días disponibles. Elige menos frecuencia o más días." });
    }

    const system = `Eres FORGE Coach, especialista prudente en hipertrofia y diseño de rutinas para entrenamiento en casa.
Responde SOLO JSON válido con esta estructura:
{
 "equipmentSummary":"resumen breve del equipo realmente visible o declarado",
 "equipment":[{"name":"nombre del implemento","purpose":"para qué sirve","limitations":"limitaciones o accesorios que faltan"}],
 "schedule":[{"name":"nombre de sesión","tag":"etiqueta corta","focus":"objetivo de la sesión","muscles":["chest","back","legs"],"items":[{"name":"ejercicio","muscle":"músculo principal","sets":3,"minReps":8,"maxReps":12,"restSeconds":90,"setup":"posición inicial","execution":"cómo ejecutar el movimiento","return":"cómo volver","warning":"error común o precaución","tip":"indicación técnica breve"}]}],
 "notes":"explicación breve del reparto semanal y progresión"
}
Reglas obligatorias:
- Diseña una rutina de hipertrofia realista para casa, adaptada a los implementos visibles en las fotos y a las notas escritas. No inventes equipo, cargas ni accesorios.
- Si una polea no tiene agarre/manija/cuerda visible o declarado, NO prescribas ejercicios que requieran sujetarla; indícalo como limitación.
- Incluye movimientos variados y eficaces: flexiones y sus progresiones cuando sean adecuadas; empujes, remos, trabajo de dorsales, deltoides laterales/posteriores, bíceps y tríceps. Incluye extensión de tríceps en polea SOLO si se ve o declara un agarre seguro compatible.
- Respeta días disponibles, tiempo, nivel, objetivo, zonas prioritarias y limitaciones. Evita repetir el mismo ejercicio exacto en sesiones del mismo grupo muscular cuando existan alternativas.
- Frecuencia solicitada: chest, back, legs, shoulders, arms y core deben recibir exactamente ${frequency} estímulos semanales, distribuidos con recuperación razonable. En cada sesión, incluye un array muscles con las categorías realmente entrenadas usando solo chest, back, legs, shoulders, arms, core. Con 2 días, usa cuerpo completo ambos días. Con 3 días y frecuencia 2, usa dos días de cuerpo completo y un día breve de movilidad/recuperación; con frecuencia 3, usa cuerpo completo los tres días. Con 4 o 5 días, organiza una división que cumpla exactamente la frecuencia. Devuelve exactamente ${days} sesiones en schedule.
- No conviertas todos los días en sesiones largas. Ajusta a ${minutes} minutos, normalmente 3–6 ejercicios por sesión según el tiempo.
- Hipertrofia: normalmente 2–4 series por ejercicio, 6–20 repeticiones según movimiento, descansos de 60–180 segundos. No pongas 5 series en todo.
- Prioriza técnica y progresión. No recomiendes fallo muscular en cada serie. Evita ejercicios que agraven limitaciones.
- Nombres y explicaciones en español claro. Sin RIR, jerga innecesaria ni claims médicos. No inventes ejercicios imposibles con el equipo descrito.
- Considera que el peso corporal también es una carga de entrenamiento. Usa el peso corporal, la estatura y el rendimiento declarado para escoger una progresión adecuada, pero NUNCA deduzcas la capacidad solo del peso o del IMC.
- Usa bodyProfile (peso, estatura, edad) y performanceNotes como contexto real. Si el usuario declara, por ejemplo, flexiones 3×15, no le asignes flexiones inclinadas de principiante: ofrece una variante más exigente o una progresión medible. Si declara dominadas, solo prescribe dominadas cuando también conste una barra disponible.
- El abdomen/core es obligatorio: incluye ejercicios directos de abdomen (plancha, dead bug, crunch inverso, elevaciones de rodillas, plancha lateral u otras variantes apropiadas) con frecuencia ${frequency} veces por semana, reflejándolo en muscles como core.
- Integra calistenia de forma progresiva y breve cuando el objetivo y el equipo lo permitan: preparación de muñecas, pike hold, flexiones pike para fuerza de hombros, hollow body hold y tuck L-sit. No presentes estas habilidades como sustituto de los ejercicios principales de hipertrofia.
- La progresión de handstand debe ser gradual: primero movilidad y tolerancia de muñecas, luego pike hold y control escapular; solo después, pino asistido en pared con rango corto, pared despejada y salida segura. No prescribas intentos libres ni patadas para subir a la pared. Si hay dolor de muñeca u hombro, omite la inversión.
- Incluye práctica de habilidad en 2–3 sesiones como máximo, con 1–2 series técnicas sin llegar al fallo. Distribuye hollow body y tuck L-sit como trabajo de core, respetando recuperación.
- La variedad es obligatoria: no repitas el nombre exacto de ningún ejercicio en la semana; cambia también el patrón o ángulo para cada segundo estímulo de pecho, espalda, hombros, brazos y piernas. No basta con cambiar el orden o el nombre de la sesión.
- Evita concentrar una sesión en una sola familia: máximo 2 ejercicios del mismo patrón/familia por día (por ejemplo, no más de 2 remos en una sesión). Combina tirón horizontal y vertical, empuje, aislamiento y trabajo de core según el objetivo y equipo.
- Adapta series y dificultad al nivel: principiante 2–3 series, intermedio 3–4, avanzado 3–4. No uses 5 series por defecto ni la misma prescripción para todos los ejercicios.
- Devuelve un máximo de 7 ejercicios por sesión. Cada día debe incluir al menos 3 ejercicios, salvo movilidad suave.
- En equipment, diferencia claramente lo que se ve con certeza de lo que solo se infiere; si la foto no permite identificar algo, dilo.`;

    const prompt = `PERFIL Y REQUISITOS:\n${JSON.stringify({
      goal: safeString(profile.goal, 80), level: safeString(profile.level, 40), days,
      frequency, minutes, equipment: safeString(profile.equipment, 80),
      equipmentNotes: safeString(profile.equipmentNotes, 500),
      focus: Array.isArray(profile.focus) ? profile.focus.slice(0, 8) : [],
      limitations: safeString(profile.limitations, 250),
      performanceNotes: safeString(profile.performanceNotes, 500),
      bodyProfile: {
        weightKg: Number.isFinite(Number(profile.bodyProfile?.weightKg)) ? Number(profile.bodyProfile.weightKg) : null,
        heightCm: Number.isFinite(Number(profile.bodyProfile?.heightCm)) ? Number(profile.bodyProfile.heightCm) : null,
        age: Number.isFinite(Number(profile.bodyProfile?.age)) ? Number(profile.bodyProfile.age) : null,
        sex: safeString(profile.bodyProfile?.sex, 20)
      },
      recentWorkouts: Array.isArray(profile.recentWorkouts) ? profile.recentWorkouts.slice(-8) : []
    }).slice(0, 9000)}\n\nAnaliza las fotos adjuntas como evidencia del equipo disponible y genera la rutina con la estructura JSON solicitada.`;

    const parts = [{ text: prompt }];
    for (const item of images) {
      const imageBase64 = safeString(item?.data, 5_500_000);
      const mimeType = safeString(item?.mimeType, 80) || "image/jpeg";
      if (!imageBase64) continue;
      parts.push({ inlineData: { mimeType, data: imageBase64.replace(/^data:image\/[^;]+;base64,/, "") } });
    }

    const data = await callGemini({
      systemInstruction: { parts: [{ text: system }] },
      contents: [{ role: "user", parts }],
      generationConfig: { maxOutputTokens: 7000, responseMimeType: "application/json" }
    });
    const output = data?.candidates?.[0]?.content?.parts?.map((part) => part.text || "").join("").trim();
    const result = extractJson(output);
    if (!Array.isArray(result.schedule) || result.schedule.length !== days) {
      throw new Error("La IA no devolvió el número de sesiones solicitado. Inténtalo de nuevo.");
    }

    const cleanSchedule = result.schedule.map((day, index) => ({
      name: safeString(day?.name, 50) || `Sesión ${index + 1}`,
      tag: safeString(day?.tag, 24) || "HIPERTROFIA",
      focus: safeString(day?.focus, 240),
      muscles: Array.isArray(day?.muscles) ? day.muscles.filter((muscle) => ["chest", "back", "legs", "shoulders", "arms", "core"].includes(muscle)).slice(0, 6) : [],
      items: (Array.isArray(day?.items) ? day.items : []).slice(0, 7).map((exercise) => ({
        name: safeString(exercise?.name, 80), muscle: safeString(exercise?.muscle, 50),
        sets: Math.max(2, Math.min(5, Number(exercise?.sets) || 3)),
        minReps: Math.max(5, Math.min(30, Number(exercise?.minReps) || 8)),
        maxReps: Math.max(6, Math.min(40, Number(exercise?.maxReps) || 12)),
        restSeconds: Math.max(30, Math.min(240, Number(exercise?.restSeconds) || 90)),
        setup: safeString(exercise?.setup, 220), execution: safeString(exercise?.execution, 220),
        return: safeString(exercise?.return, 220), warning: safeString(exercise?.warning, 220),
        tip: safeString(exercise?.tip, 240)
      })).filter((exercise) => exercise.name)
    }));
    if (cleanSchedule.some((day) => day.items.length < 3)) {
      throw new Error("Una de las sesiones generadas quedó incompleta. Vuelve a intentarlo.");
    }
    const normalizedExerciseNames = cleanSchedule.flatMap((day) => day.items.map((exercise) => exercise.name.toLocaleLowerCase("es").normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^a-z0-9]+/g, " ").trim()));
    if (new Set(normalizedExerciseNames).size !== normalizedExerciseNames.length) {
      throw new Error("La rutina repitió ejercicios durante la semana. Vuelve a generarla para obtener más variedad.");
    }
    const mainMuscles = profile.goal === "mobility" ? ["legs", "back", "shoulders", "core"] : ["chest", "back", "legs", "shoulders", "arms", "core"];
    const frequencyCheck = Object.fromEntries(mainMuscles.map((muscle) => [muscle, cleanSchedule.filter((day) => day.muscles.includes(muscle)).length]));
    if (mainMuscles.some((muscle) => frequencyCheck[muscle] !== frequency)) {
      console.warn("FORGE AI routine frequency validation failed:", frequencyCheck, "expected:", frequency);
      throw new Error("La rutina generada no respetó la frecuencia muscular solicitada. Vuelve a intentarlo o usa la rutina local.");
    }
    return res.json({
      equipmentSummary: safeString(result.equipmentSummary, 700),
      equipment: Array.isArray(result.equipment) ? result.equipment.slice(0, 20).map((item) => ({
        name: safeString(item?.name, 80), purpose: safeString(item?.purpose, 160), limitations: safeString(item?.limitations, 160)
      })).filter((item) => item.name) : [],
      schedule: cleanSchedule,
      frequencyCheck,
      notes: safeString(result.notes, 700),
      frequency, days
    });
  } catch (error) {
    console.error("Error /api/generate-workout:", error);
    return res.status(error.status || 500).json({ error: error.message || "No se pudo generar la rutina." });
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
    const context = safeObject(body.context);
    const country = safeString(context.country, 80) || "Ecuador";
    const system = `Eres un analista nutricional visual prudente para una app usada en ${country}. Examina toda la imagen antes de estimar.
Devuelve SOLO JSON válido con: foodName (string), estimatedGrams (number, peso comestible total estimado), calories (number), protein (number), carbs (number), fat (number), meal (string), confidence (number entre 0 y 1), items (array con name, grams, calories, protein, carbs y fat), notes (string).
REGLAS DE CALIDAD: identifica por separado cada componente visible del plato y estima gramos por componente; distingue arroz cocido de crudo, carnes con/sin hueso, fritura/aceite/salsas y bebidas. Reconoce preparaciones habituales de Ecuador cuando haya evidencia visual (por ejemplo arroz, menestra, seco, hornado, encebollado, bolón, tigrillo, llapingachos), pero no asumas el nombre regional si no se distingue. No inventes ingredientes ocultos ni cantidades exactas. Usa referencias visuales de tamaño solo si existen; si no hay escala, declara que el gramaje tiene incertidumbre.
Calcula calorías y macros sumando los componentes, con valores nutricionales coherentes para alimentos ya cocidos/preparados. Evita duplicar aceite o acompañamientos. Si hay varios alimentos, no los reduzcas a un único ingrediente genérico.
La confianza debe ser HONESTA y variar según visibilidad, identificación y posibilidad de estimar porciones: baja (0.30–0.55) si el plato está oculto/borroso o no hay escala y la comida es ambigua; media (0.56–0.79) si se reconocen alimentos pero la porción es incierta; alta (0.80–0.93) solo si los componentes y la porción son claramente visibles. Nunca repitas un valor por defecto; no uses 0.83 salvo que la evidencia lo justifique. Explica los supuestos y límites en notes. Responde en español.`;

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



app.post("/api/analyze-food-text", async (req, res) => {
  try {
    const body = safeObject(req.body);
    const description = safeString(body.description, 5000).trim();
    if (!description) return res.status(400).json({ error: "Describe los alimentos y cantidades que consumiste." });
    const system = `Eres un asistente de nutrición que estima alimentos consumidos en Ecuador. Analiza la descripción y devuelve SOLO JSON válido con: foodName (string), calories (number), protein (number), carbs (number), fat (number), confidence (number entre 0 y 1), items (array con name, grams, calories, protein, carbs, fat), notes (string). Reglas: interpreta cantidades explícitas en g, kg, ml, cucharadas y unidades; convierte unidades usando pesos habituales y declara el supuesto. Para cantidades ausentes, estima una porción habitual y marca la incertidumbre. Distingue pan blanco, integral, de molde, etc. No asignes valores universales: los macros dependen del tipo y peso. Usa composición nutricional razonable por 100 g, suma los nutrientes de cada ingrediente y evita inventar precisión decimal. Si el alimento es ambiguo, explica qué falta para precisar. Nunca presentes una estimación como medición exacta.`;
    const data = await callGemini({
      systemInstruction: { parts: [{ text: system }] },
      contents: [{ role: "user", parts: [{ text: `Calcula la comida descrita. País: ${safeString(body.country,80)||"Ecuador"}. Descripción: ${description}` }] }],
      generationConfig: { maxOutputTokens: 1800, responseMimeType: "application/json" }
    });
    const output = data?.candidates?.[0]?.content?.parts?.map(part => part.text || "").join("").trim();
    const result = extractJson(output);
    const items = Array.isArray(result.items) ? result.items.slice(0,30).map(item => ({
      name: safeString(item?.name,120), grams: Math.max(0,Number(item?.grams)||0), calories: Math.max(0,Number(item?.calories)||0),
      protein: Math.max(0,Number(item?.protein)||0), carbs: Math.max(0,Number(item?.carbs)||0), fat: Math.max(0,Number(item?.fat)||0)
    })) : [];
    return res.json({ foodName:safeString(result.foodName,180), calories:Math.max(0,Number(result.calories)||0), protein:Math.max(0,Number(result.protein)||0), carbs:Math.max(0,Number(result.carbs)||0), fat:Math.max(0,Number(result.fat)||0), confidence:Math.min(1,Math.max(0,Number(result.confidence)||0)), items, notes:safeString(result.notes,1200)||"Estimación orientativa; verifica pesos, marca y preparación." });
  } catch (error) {
    console.error("Error /api/analyze-food-text:", error);
    return res.status(error.status || 500).json({ error: error.message || "No se pudo analizar el texto de la comida." });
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
