package com.example.nghenhac.ui.search;

import androidx.lifecycle.ViewModelProvider;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.nghenhac.MainActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class Task14SearchCancellationTest {
    @Test public void editingAndSourceSwitchCancelScheduledRequests() throws Exception {
        try (ActivityScenario<MainActivity> screen = ActivityScenario.launch(MainActivity.class)) {
            screen.onActivity(host -> {
                var model = new ViewModelProvider(host).get(SearchViewModel.class);
                model.source(SearchViewModel.Source.YOUTUBE);
                model.search("first controlled value", false);
                assertTrue(model.state().getValue().loading());
                model.editQuery("different value");
                assertFalse(model.state().getValue().loading());
                model.search("second controlled value", false);
                model.source(SearchViewModel.Source.LOCAL);
                assertEquals("", model.lastQuery());
                assertFalse(model.state().getValue().loading());
                assertEquals(0, model.state().getValue().count());
            });
            Thread.sleep(450);
            screen.onActivity(host -> {
                var model = new ViewModelProvider(host).get(SearchViewModel.class);
                assertEquals(SearchViewModel.Source.LOCAL, model.source());
                assertFalse(model.state().getValue().searched());
                assertNull(model.state().getValue().error());
            });
        }
    }
}
