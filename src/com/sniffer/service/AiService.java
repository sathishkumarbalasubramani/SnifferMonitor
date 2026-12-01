package com.sniffer.service;

import com.sniffer.model.AiResponse;

public interface AiService {
	/**
     * Sends the prepared Sniffer Farm context and user question
     * to the configured AI provider.
     *
     * @param context  current monitoring context built by AiContextBuilder
     * @param question question entered by the user
     * @return AI response
     */
    AiResponse ask(String context, String question);
}