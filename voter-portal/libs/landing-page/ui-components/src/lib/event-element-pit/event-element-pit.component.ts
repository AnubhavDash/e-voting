/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {EventElement} from "@vp/landing-page-utils-types";
import {Component, Input} from '@angular/core';
import {ContentElementComponent} from "../content-element/content-element.component";
import {ContentElementContainerComponent} from "../content-element-container/content-element-container.component";
import {ContentElementParagraphComponent} from "../content-element-paragraph/content-element-paragraph.component";


@Component({
	selector: 'vp-event-element-pit',
	standalone: true,
	imports: [
		ContentElementContainerComponent,
		ContentElementComponent,
		ContentElementParagraphComponent
	],
	templateUrl: './event-element-pit.component.html'
})
export class EventElementPitComponent {
	@Input({ required: true }) eventElement!: EventElement;
}