package com.improvedchat;

import java.awt.BorderLayout;
import java.awt.event.FocusEvent;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SwingUtilities;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ChatSpinnerCommitTest
{
	@Test
	public void enterAndFocusLossCommitValidSecondsOnce() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			AtomicInteger saved = new AtomicInteger(5);
			AtomicInteger writes = new AtomicInteger();
			JPanel row = (JPanel) ChatPanelComponents.spinnerRow("Fade (sec)", 5, 0, 300, 1, value ->
			{
				saved.set(value);
				writes.incrementAndGet();
			});
			JSpinner spinner = (JSpinner) ((BorderLayout) row.getLayout()).getLayoutComponent(BorderLayout.EAST);
			var text = (javax.swing.JTextField) spinner.getEditor();
			text.setText("123");
			text.postActionEvent();
			assertEquals(123, saved.get());
			text.setText("0");
			for (var listener : text.getFocusListeners())
				listener.focusLost(new FocusEvent(text, FocusEvent.FOCUS_LOST));
			assertEquals(0, saved.get());
			text.setText("301");
			text.postActionEvent();
			assertEquals(0, saved.get());
			assertEquals("0", text.getText());
			assertEquals(2, writes.get());
		});
	}

	@Test
	public void signedValuesInvalidEditsAndArrowStepsUseTheSameModel() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			AtomicInteger saved = new AtomicInteger();
			JPanel row = (JPanel) ChatPanelComponents.spinnerRow("X Offset", 0, -500, 500, 1, saved::set);
			JSpinner spinner = (JSpinner) ((BorderLayout) row.getLayout()).getLayoutComponent(BorderLayout.EAST);
			var field = (javax.swing.JTextField) spinner.getEditor();
			field.setText(" -500 ");
			field.postActionEvent();
			assertEquals(-500, saved.get());
			for (String value : new String[]{"", "-501", "500px", "1.5", "2147483648"})
			{
				field.setText(value);
				field.postActionEvent();
				assertEquals(-500, saved.get());
				assertEquals("-500", field.getText());
			}
			spinner.setValue(spinner.getNextValue());
			assertEquals(-499, saved.get());
			assertEquals("-499", field.getText());
		});
	}
}
