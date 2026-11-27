package com.example.nasyidasshafa;

import org.junit.Test;
import static org.junit.Assert.*;
import com.example.nasyidasshafa.utils.CloudinaryHelper;

public class ExampleUnitTest {
    @Test
    public void addition_isCorrect() {
        assertEquals(4, 2 + 2);
    }

    @Test
    public void extractPublicId_isCorrect() {
        assertEquals("sample", CloudinaryHelper.extractPublicId("https://res.cloudinary.com/demo/image/upload/v1234/sample.jpg"));
        assertEquals("folder/sample", CloudinaryHelper.extractPublicId("https://res.cloudinary.com/demo/image/upload/v1234/folder/sample.png"));
        assertEquals("sample", CloudinaryHelper.extractPublicId("https://res.cloudinary.com/demo/image/upload/sample.jpg"));
        assertNull(CloudinaryHelper.extractPublicId("https://example.com/other.jpg"));
        assertNull(CloudinaryHelper.extractPublicId(null));
    }
}