package com.sniffer.main;

import com.sniffer.state.StateManager;

public class TestStateManager {

    public static void main(String[] args) {

        StateManager manager =
                new StateManager();

        manager.updateState(
                "LAB2_14",
                "CONGESTED");

        manager.updateState(
                "LAB2_15",
                "GOOD");

        manager.save();

        System.out.println(
                manager.getPreviousState(
                        "LAB2_14"));
    }
}