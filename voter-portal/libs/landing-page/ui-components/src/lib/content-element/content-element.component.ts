/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, Input} from '@angular/core';
import {ContentElementAlertComponent} from "../content-element-alert/content-element-alert.component";
import {DynamicHeadingComponent} from "@vp/shared-ui-components";
import {TranslateTextPipe} from "e-voting-libraries-ui-kit";
import {ContentElementContainerComponent} from "../content-element-container/content-element-container.component";
import {ContentElementParagraphComponent} from "../content-element-paragraph/content-element-paragraph.component";
import {
	ContentElement,
	isAlertContentElement,
	isContainerContentElement,
	isHeadingContentElement,
	isParagraphContentElement
} from "@vp/landing-page-utils-types";


@Component({
	selector: 'vp-content-element',
	standalone: true,
	templateUrl: './content-element.component.html',
	imports: [
		DynamicHeadingComponent,
		TranslateTextPipe,
		ContentElementAlertComponent,
		ContentElementContainerComponent,
		ContentElementParagraphComponent
	]
})
export class ContentElementComponent {
	@Input({ required: true }) contentElement!: ContentElement;
	protected readonly isHeadingContentElement = isHeadingContentElement;
	protected readonly isParagraphContentElement = isParagraphContentElement;
	protected readonly isAlertContentElement = isAlertContentElement;
	protected readonly isContainerContentElement = isContainerContentElement;
}