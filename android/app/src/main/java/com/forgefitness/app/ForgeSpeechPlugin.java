package com.forgefitness.app;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;

import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.util.ArrayList;

@CapacitorPlugin(name = "ForgeSpeech", permissions = {
    @Permission(alias = "microphone", strings = { Manifest.permission.RECORD_AUDIO })
})
public class ForgeSpeechPlugin extends Plugin {
    private SpeechRecognizer recognizer;
    private PluginCall activeCall;

    @PluginMethod
    public void startListening(PluginCall call) {
        if (getPermissionState("microphone") != PermissionState.GRANTED) {
            requestPermissionForAlias("microphone", call, "microphonePermissionResult");
            return;
        }
        beginRecognition(call);
    }

    @PermissionCallback
    private void microphonePermissionResult(PluginCall call) {
        if (getPermissionState("microphone") == PermissionState.GRANTED) beginRecognition(call);
        else call.reject("Debes permitir el micrófono para dictar alimentos.", "PERMISSION_DENIED");
    }

    private void beginRecognition(PluginCall call) {
        if (!SpeechRecognizer.isRecognitionAvailable(getContext())) {
            call.reject("Android no tiene un servicio de reconocimiento de voz disponible.", "SPEECH_UNAVAILABLE");
            return;
        }
        stopRecognizer();
        activeCall = call;
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(getContext());
            recognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) {}
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onPartialResults(Bundle partialResults) {}
                @Override public void onEvent(int eventType, Bundle params) {}
                @Override public void onError(int error) {
                    PluginCall pending = activeCall;
                    stopRecognizer();
                    if (pending != null) pending.reject(errorMessage(error), "SPEECH_RECOGNITION_ERROR");
                }
                @Override public void onResults(Bundle results) {
                    PluginCall pending = activeCall;
                    ArrayList<String> matches = results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String text = matches == null || matches.isEmpty() ? "" : matches.get(0);
                    stopRecognizer();
                    if (pending != null) {
                        JSObject result = new JSObject();
                        result.put("text", text);
                        pending.resolve(result);
                    }
                }
            });
            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-EC");
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-EC");
            intent.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            recognizer.startListening(intent);
        } catch (Exception e) {
            PluginCall pending = activeCall;
            stopRecognizer();
            if (pending != null) pending.reject("No se pudo iniciar el reconocimiento: " + e.getMessage());
        }
    }

    private String errorMessage(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_AUDIO: return "Error de audio. Comprueba el micrófono.";
            case SpeechRecognizer.ERROR_CLIENT: return "Se interrumpió el reconocimiento de voz.";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "No se concedió el permiso del micrófono.";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "No hay conexión para reconocer la voz.";
            case SpeechRecognizer.ERROR_NO_MATCH: return "No se reconoció ninguna frase. Inténtalo otra vez.";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "El micrófono está ocupado. Inténtalo de nuevo.";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "No se detectó voz. Inténtalo de nuevo.";
            default: return "No se pudo reconocer la voz (código " + error + ").";
        }
    }

    private void stopRecognizer() {
        if (recognizer != null) {
            try { recognizer.cancel(); } catch (Exception ignored) {}
            try { recognizer.destroy(); } catch (Exception ignored) {}
            recognizer = null;
        }
        activeCall = null;
    }

    @Override
    protected void handleOnDestroy() {
        stopRecognizer();
        super.handleOnDestroy();
    }
}
