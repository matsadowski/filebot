package org.ing.filebot.service;

import org.ing.filebot.model.dto.ExecuteFromFileRequestDto;
import org.ing.filebot.model.dto.ExecutionResponseDto;
import org.ing.filebot.model.dto.FilebotRequestDto;

public interface FileBotService {

    ExecutionResponseDto execute(FilebotRequestDto request);

    ExecutionResponseDto executeFromFile(ExecuteFromFileRequestDto request);
}
