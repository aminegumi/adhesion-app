package com.projet.adhesionapp.ai.web;

import com.projet.adhesionapp.ai.service.SyntheticLlmRelay;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/demo")
public class SyntheticLlmController {
    private final SyntheticLlmRelay relay;
    public SyntheticLlmController(SyntheticLlmRelay relay) { this.relay = relay; }

    @PostMapping("/{scenario}")
    public SyntheticLlmRelay.Result demo(@PathVariable SyntheticLlmRelay.Scenario scenario) {
        return relay.invoke(scenario);
    }
}
