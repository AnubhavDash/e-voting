/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import { Component, Input } from '@angular/core';
import {MarkdownPipe, TranslatableText, TranslateTextPipe} from "e-voting-libraries-ui-kit";

@Component({
	selector: 'vp-content-element-paragraph',
	standalone: true,
	imports: [
		TranslateTextPipe,
		MarkdownPipe,
		MarkdownPipe
	],
	templateUrl: './content-element-paragraph.component.html'
})
export class ContentElementParagraphComponent {
	@Input({ required: true }) text!: TranslatableText;
}
